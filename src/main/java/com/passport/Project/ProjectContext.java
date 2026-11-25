/*
 * Copyright (c) 2026 Lin Mao
 *
 * This software is licensed under Mulan PSL v2.
 * You can use this software according to the terms and conditions of the Mulan PSL v2.
 * You may obtain a copy of Mulan PSL v2 at:
 *          http://license.coscl.org.cn/MulanPSL2
 *
 * THIS SOFTWARE IS PROVIDED ON AN "AS IS" BASIS, WITHOUT WARRANTIES OF ANY KIND,
 * EITHER EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO NON-INFRINGEMENT,
 * MERCHANTABILITY OR FIT FOR A PARTICULAR PURPOSE.
 * See the Mulan PSL v2 for more details.
 */
package com.passport.Project;

import com.passport.config.CardConfig;
import com.passport.enhanced.DGType;
import com.passport.lds.mrz.model.MrzComponents;
import com.passport.lds.mrz.parser.ChinaMrzParser;
import org.jmrtd.lds.icao.DG1File;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.Map;

/**
 * ProjectContext - 项目上下文，所有配置、路径、密钥的统一访问点。
 * <p>
 * 启动时从 CardConfig 和文件系统加载配置，之后不依赖 CardConfig。
 * 所有命令通过此上下文获取数据，不直接访问 CardConfig 或读卡器实现。
 */
public class ProjectContext {

    // ==================== 单例 ====================

    private static ProjectContext instance;

    public static synchronized ProjectContext getInstance() {
        if (instance == null) {
            instance = new ProjectContext();
        }
        return instance;
    }

    // ==================== 内部状态 ====================

    private final Path workDir;
    private final Path keysDir;

    // GP 密钥（从 CardConfig 读取）
    private final String keyEnc;
    private final String keyMac;
    private final String keyDek;

    // 读卡器配置
    private final int readerIndex;
    private final String readerName;

    // Applet AID
    private final String appletAID;

    // BAC 参数（从 mrz.txt / bac.txt / dg1.bin 加载）
    private String documentNumber;
    private String birthDate;
    private String expiryDate;
    private String mrz;

    // 是否已初始化
    private boolean initialized = false;

    // ==================== 文件名常量 ====================

    private static final Map<DGType, String> DG_FILE_NAMES = new HashMap<>();
    private static final Map<DGType, String> READ_DG_FILE_NAMES = new HashMap<>();

    static {
        DG_FILE_NAMES.put(DGType.DG1, "dg1.bin");
        DG_FILE_NAMES.put(DGType.DG2, "dg2.bin");
        DG_FILE_NAMES.put(DGType.DG5, "dg5.bin");
        DG_FILE_NAMES.put(DGType.DG11, "dg11.bin");
        DG_FILE_NAMES.put(DGType.DG12, "dg12.bin");
        DG_FILE_NAMES.put(DGType.DG15, "dg15.bin");
        DG_FILE_NAMES.put(DGType.SOD, "sod.bin");
        DG_FILE_NAMES.put(DGType.COM, "ef.com.bin");

        READ_DG_FILE_NAMES.put(DGType.DG1, "read_dg1.bin");
        READ_DG_FILE_NAMES.put(DGType.DG2, "read_dg2.bin");
        READ_DG_FILE_NAMES.put(DGType.DG5, "read_dg5.bin");
        READ_DG_FILE_NAMES.put(DGType.DG11, "read_dg11.bin");
        READ_DG_FILE_NAMES.put(DGType.DG12, "read_dg12.bin");
        READ_DG_FILE_NAMES.put(DGType.DG15, "read_dg15.bin");
        READ_DG_FILE_NAMES.put(DGType.SOD, "read_sod.bin");
        READ_DG_FILE_NAMES.put(DGType.COM, "read_ef.com.bin");
    }

    // ==================== 构造函数（私有） ====================

    private ProjectContext() {
        CardConfig config = CardConfig.getInstance();

        // 工作目录
        String workDirStr = config.getWorkDir();
        this.workDir = Paths.get(workDirStr);
        this.keysDir = this.workDir.resolve("keys");

        // GP 密钥
        this.keyEnc = config.getKeyEnc();
        this.keyMac = config.getKeyMac();
        this.keyDek = config.getKeyDek();

        // 读卡器
        this.readerIndex = config.getReaderIndex();
        this.readerName = config.getReaderName();

        // Applet AID
        this.appletAID = config.getAppletAID();

        // 确保目录存在
        try {
            Files.createDirectories(workDir);
            Files.createDirectories(keysDir);
        } catch (Exception e) {
            System.err.println("[ProjectContext] Warning: Failed to create directories: " + e.getMessage());
        }
    }

    // ==================== 初始化方法 ====================

    /**
     * 加载 BAC 参数
     * 优先级：mrz.txt → bac.txt → dg1.bin → 默认值
     * 由 quick-start 或命令调用，在需要时加载
     */
    public void loadBacParams() {
        if (initialized) {
            return;
        }

        Path mrzFile = workDir.resolve("mrz.txt");
        Path bacFile = workDir.resolve("bac.txt");
        Path dg1File = workDir.resolve("dg1.bin");

        try {
            // 1. 尝试从 mrz.txt 加载
            if (Files.exists(mrzFile)) {
                String content = new String(Files.readAllBytes(mrzFile)).trim();
                this.mrz = content;
                parseMrz(content);
                initialized = true;
                System.out.println("[ProjectContext] Loaded BAC params from mrz.txt");
                return;
            }

            // 2. 尝试从 bac.txt 加载
            if (Files.exists(bacFile)) {
                String content = new String(Files.readAllBytes(bacFile)).trim();
                String[] parts = content.split(",");
                if (parts.length == 3) {
                    this.documentNumber = parts[0].trim();
                    this.birthDate = parts[1].trim();
                    this.expiryDate = parts[2].trim();
                    initialized = true;
                    System.out.println("[ProjectContext] Loaded BAC params from bac.txt");
                    return;
                }
            }

            // 3. 尝试从 dg1.bin 解析 MRZ
            if (Files.exists(dg1File)) {
                byte[] data = Files.readAllBytes(dg1File);
                try (InputStream in = new ByteArrayInputStream(data)) {
                    DG1File dg1 = new DG1File(in);
                    String mrzFromDg1 = dg1.getMRZInfo().toString();
                    if (mrzFromDg1 != null && !mrzFromDg1.isEmpty()) {
                        this.mrz = mrzFromDg1;
                        parseMrz(mrzFromDg1);
                        initialized = true;
                        System.out.println("[ProjectContext] Loaded BAC params from dg1.bin");
                        return;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[ProjectContext] Warning: Failed to load BAC params: " + e.getMessage());
        }

        // 4. 使用默认值
        this.documentNumber = "CA3273201";
        this.birthDate = "810803";
        this.expiryDate = "290117";
        System.out.println("[ProjectContext] Using default BAC params");
    }

    /**
     * 从 MRZ 字符串解析 BAC 参数
     * 使用 ChinaMrzParser 支持 TD1/TD2/TD3 格式
     */
    private void parseMrz(String mrzStr) {
        String cleaned = mrzStr.replaceAll("\\s+", "");

        // 尝试使用 MRZ 解析器
        try {
            ChinaMrzParser parser = new ChinaMrzParser();
            parser.parse(cleaned);
            MrzComponents comps = parser.getComponents();
            this.documentNumber = comps.getDocumentNumber();
            this.birthDate = comps.getBirthDate();
            this.expiryDate = comps.getExpiryDate();
            return;
        } catch (Exception e) {
            // MRZ 解析失败，尝试 BAC 格式
        }

        // 降级：尝试 BAC 格式（docNr,dob,doe）
        String[] parts = cleaned.split(",");
        if (parts.length == 3) {
            this.documentNumber = parts[0].trim();
            this.birthDate = parts[1].trim();
            this.expiryDate = parts[2].trim();
            return;
        }

        // 最后的降级：尝试 TD3 固定位置截取（兼容旧项目文件）
        if (cleaned.length() >= 30) {
            this.documentNumber = cleaned.substring(2, 11);
            this.birthDate = cleaned.substring(21, 27);
            this.expiryDate = cleaned.substring(13, 19);
        }
    }

    // ==================== 路径方法 ====================

    public Path getWorkDir() {
        return workDir;
    }

    public Path getKeysDir() {
        return keysDir;
    }

    /**
     * 获取 DG 文件的完整路径
     */
    public Path getDgPath(DGType dgType) {
        String fileName = DG_FILE_NAMES.get(dgType);
        if (fileName == null) {
            throw new IllegalArgumentException("Unsupported DG type: " + dgType);
        }
        return workDir.resolve(fileName);
    }

    /**
     * 获取读取的 DG 文件路径（read_*.bin）
     */
    public Path getReadDgPath(DGType dgType) {
        String fileName = READ_DG_FILE_NAMES.get(dgType);
        if (fileName == null) {
            throw new IllegalArgumentException("Unsupported DG type: " + dgType);
        }
        return workDir.resolve(fileName);
    }

    /**
     * 获取密钥文件路径
     */
    public Path getKeyPath(String fileName) {
        return keysDir.resolve(fileName);
    }

    /**
     * 获取 AA 私钥路径
     */
    public Path getAaPrivateKeyPath() {
        return keysDir.resolve("aa_private.der");
    }

    /**
     * 获取 AA 公钥路径
     */
    public Path getAaPublicKeyPath() {
        return keysDir.resolve("aa_public.der");
    }

    /**
     * 获取 SOD 私钥路径
     */
    public Path getSodPrivateKeyPath() {
        return keysDir.resolve("sod_private.der");
    }

    /**
     * 获取 SOD 证书路径
     */
    public Path getSodCertPath() {
        return keysDir.resolve("sod_cert.der");
    }

    /**
     * 获取 SOD 公钥路径
     */
    public Path getSodPublicKeyPath() {
        return keysDir.resolve("sod_public.der");
    }

    // ==================== 配置获取方法 ====================

    public String getKeyEnc() {
        return keyEnc;
    }

    public String getKeyMac() {
        return keyMac;
    }

    public String getKeyDek() {
        return keyDek;
    }

    public String[] getKeyArgs() {
        return new String[]{
                "--key-enc", keyEnc,
                "--key-mac", keyMac,
                "--key-dek", keyDek
        };
    }

    public int getReaderIndex() {
        return readerIndex;
    }

    public String getReaderName() {
        return readerName;
    }

    public String getAppletAID() {
        return appletAID;
    }

    // ==================== BAC 参数获取 ====================

    public String getDocumentNumber() {
        if (!initialized) loadBacParams();
        return documentNumber;
    }

    public String getBirthDate() {
        if (!initialized) loadBacParams();
        return birthDate;
    }

    public String getExpiryDate() {
        if (!initialized) loadBacParams();
        return expiryDate;
    }

    public String getMrz() {
        if (!initialized) loadBacParams();
        return mrz;
    }

    public boolean isBacLoaded() {
        return initialized;
    }

    // ==================== 密钥加载方法 ====================

    /**
     * 加载 AA 私钥（优先从 keys 目录，否则从资源加载）
     */
    public PrivateKey loadAaPrivateKey() throws Exception {
        Path path = getAaPrivateKeyPath();
        if (Files.exists(path)) {
            return com.passport.util.KeyGenUtil.loadPrivateKey(path.toString());
        }
        // 从资源加载
        try (InputStream in = getClass().getResourceAsStream("/keys/aa_private.der")) {
            if (in == null) {
                throw new Exception("AA private key not found in resources or keys directory");
            }
            byte[] data = in.readAllBytes();
            return com.passport.util.KeyGenUtil.loadPrivateKeyFromBytes(data);
        }
    }

    /**
     * 加载 SOD 证书（优先从 keys 目录，否则从资源加载）
     */
    public X509Certificate loadSodCertificate() throws Exception {
        Path path = getSodCertPath();
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                java.security.cert.CertificateFactory cf = java.security.cert.CertificateFactory.getInstance("X.509");
                return (X509Certificate) cf.generateCertificate(in);
            }
        }
        // 从资源加载
        try (InputStream in = getClass().getResourceAsStream("/keys/sod_cert.der")) {
            if (in == null) {
                throw new Exception("SOD certificate not found in resources or keys directory");
            }
            java.security.cert.CertificateFactory cf = java.security.cert.CertificateFactory.getInstance("X.509");
            return (X509Certificate) cf.generateCertificate(in);
        }
    }

    // ==================== 资源路径 ====================

    /**
     * 获取 JAR 内资源路径（用于 quick-start 复制资源）
     */
    public String getResourcePath(String relativePath) {
        return "/" + relativePath;
    }

    // ==================== 状态检查 ====================

    /**
     * 检查项目目录是否已初始化
     */
    public boolean isProjectInitialized() {
        return Files.exists(workDir) && Files.exists(workDir.resolve("config.json"));
    }
}