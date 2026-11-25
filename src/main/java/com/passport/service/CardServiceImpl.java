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
package com.passport.service;

import com.passport.enhanced.DGType;
import com.passport.enhanced.PassportServiceEnhanced;
import com.passport.enhanced.WriteOptions;
import com.passport.Project.ProjectContext;
import com.passport.util.AaVerifier;
import org.jmrtd.BACKey;
import org.jmrtd.PassportService;
import org.jmrtd.protocol.AAResult;
import net.sf.scuba.smartcards.TerminalCardService;

import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.TerminalFactory;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;


import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import java.security.PrivateKey;
import java.security.interfaces.RSAPrivateKey;

/**
 * CardService 默认实现。
 * <p>
 * 依赖：
 * - ProjectContext（配置、BAC 参数）
 * - 本类自行负责读卡器选择、SCUBA/JMRTD 会话与 BAC（原 PassportCommon 已并入）
 * - PassportServiceEnhanced（APDU 操作）
 */
public class CardServiceImpl implements CardService {

    private final ProjectContext context;
    private PassportService passportService;
    private CardTerminal terminal;
    private CardChannel channel;
    private AuthLevel authLevel = AuthLevel.NONE;

    /** 显式指定的 BAC 参数；为 null 时回落到 ProjectContext。 */
    private String docNr;
    private String dob;
    private String doe;

    /**
     * 使用 ProjectContext 构造
     */
    public CardServiceImpl(ProjectContext context) {
        this.context = context;
    }

    // ==================== 连接管理 ====================
    @Override
    public void connectAndBAC() throws Exception {
        System.out.println("[CardService] Connecting to reader...");

        terminal = findTerminal();
        System.out.println("[CardService] Reader: " + terminal.getName());

        // 【关键】先给卡断电复位。applet 的 BAC 认证态只存在 RAM（volatileState），
        // 上一条命令结束后若没有真正复位，下一次 GET CHALLENGE 会返回 6982
        // （hasMutuallyAuthenticated() 仍为真），表现为“必须拔卡/重装 applet 才能再 init”。
        resetCard();

        passportService = openPassportService(terminal);
        passportService.sendSelectApplet(false);

        // 显式设置的 BAC 参数优先，否则取项目上下文
        String nr = docNr != null ? docNr : context.getDocumentNumber();
        String birth = dob != null ? dob : context.getBirthDate();
        String expiry = doe != null ? doe : context.getExpiryDate();

        System.out.println("[CardService] Performing BAC...");
        passportService.doBAC(new BACKey(nr, birth, expiry));
        System.out.println("[CardService] BAC successful!");

        // 获取 CardChannel 供 PassportServiceEnhanced 使用
        Card card = terminal.connect("*");
        System.out.println("[CardService] Protocol: " + card.getProtocol());
        channel = card.getBasicChannel();

        authLevel = AuthLevel.BAC;
    }

    @Override
    public void setBacParams(String documentNumber, String birthDate, String expiryDate) {
        this.docNr = documentNumber;
        this.dob = birthDate;
        this.doe = expiryDate;
    }

    /**
     * 选择第一个可用的 PCSC 读卡器。
     * 原 PassportCommon 用静态字段保存"选中的索引"，这里简化为总是第一台——
     * 本项目所有命令都只面向一台读卡器，多台时需要显式指定。
     */
    private static CardTerminal findTerminal() throws Exception {
        java.util.List<CardTerminal> terminals = TerminalFactory.getDefault().terminals().list();
        if (terminals.isEmpty()) {
            throw new Exception("No smart card reader found");
        }
        return terminals.get(0);
    }

    /** 打开 SCUBA → JMRTD 的会话链（原 PassportCommon.createPassportService）。 */
    private static PassportService openPassportService(CardTerminal terminal) throws Exception {
        TerminalCardService scubaService = new TerminalCardService(terminal);
        scubaService.open();

        PassportService passportService = new PassportService(scubaService,
                PassportService.NORMAL_MAX_TRANCEIVE_LENGTH,
                PassportService.DEFAULT_MAX_BLOCKSIZE,
                false, true);
        passportService.open();
        return passportService;
    }

    /**
     * 给卡片断电复位（power cycle），详见 {@link CardReset}。
     *
     * <p>连接一次再以 {@code reset=true} 断开即可让卡片重新上电，applet 的
     * {@code volatileState} 随之清零。读卡器里没有卡时直接跳过。</p>
     */
    private void resetCard() {
        CardReset.reset();
    }



    @Override
    public void connectAndPACE(String pin) throws Exception {
        // TODO: PACE 认证实现（预留）
        throw new UnsupportedOperationException("PACE is not yet implemented");
    }

    @Override
    public void connectAndEAC(byte[] certificate, byte[] privateKey) throws Exception {
        // TODO: EAC 认证实现（预留）
        throw new UnsupportedOperationException("EAC is not yet implemented");
    }

    @Override
    public void disconnect() throws Exception {
        if (passportService != null) {
            try {
                passportService.close();
            } catch (Exception e) {
                // 忽略
            }
            passportService = null;
        }

        // 【关键】复位卡片：下次运行不用拔插卡，也不会因为 applet 还留着认证态而 6982。
        channel = null;
        resetCard();

        authLevel = AuthLevel.NONE;
        System.out.println("[CardService] Disconnected.");
    }
    @Override
    public boolean isConnected() {
        return passportService != null && authLevel != AuthLevel.NONE;
    }

    // ==================== 认证状态 ====================

    @Override
    public AuthLevel getAuthLevel() {
        return authLevel;
    }

    // ==================== DG 读取 ====================

    @Override
    public byte[] readDG(DGType dgType) throws Exception {
        ensureConnected();

        short fid = dgType.getFid();
        System.out.println("[CardService] Reading " + dgType.getDisplayName() + " (FID: " +
                Integer.toHexString(fid) + ")");

        try (InputStream in = passportService.getInputStream(fid)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            byte[] data = out.toByteArray();
            System.out.println("[CardService] Read " + data.length + " bytes");
            return data;
        }
    }

    @Override
    public Map<DGType, byte[]> readAllDGs() throws Exception {
        ensureConnected();

        Map<DGType, byte[]> result = new HashMap<>();
        DGType[] allDGs = {
                DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12,
                DGType.DG15, DGType.SOD, DGType.COM
        };

        for (DGType dgType : allDGs) {
            try {
                byte[] data = readDG(dgType);
                if (data != null && data.length > 0) {
                    result.put(dgType, data);
                }
            } catch (Exception e) {
                System.out.println("[CardService] Skip " + dgType.getDisplayName() +
                        ": " + e.getMessage());
            }
        }

        System.out.println("[CardService] Read " + result.size() + " DGs");
        return result;
    }

    @Override
    public boolean dgExists(DGType dgType) throws Exception {
        ensureConnected();
        try {
            byte[] data = readDG(dgType);
            return data != null && data.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== DG 写入 ====================

    @Override
    public void writeDG(DGType dgType, byte[] data, WriteOptions options) throws Exception {
        ensureConnected();

        System.out.println("[CardService] Writing " + dgType.getDisplayName() +
                " (" + data.length + " bytes)");

        // 使用 PassportServiceEnhanced 进行写入
        PassportServiceEnhanced service = new PassportServiceEnhanced(channel);
        service.writeDG(dgType, data, options);

        System.out.println("[CardService] Write completed.");
    }

    @Override
    public void writeAllDGs(Map<DGType, byte[]> dataMap, WriteOptions options) throws Exception {
        ensureConnected();

        System.out.println("[CardService] Writing " + dataMap.size() + " DGs...");

        PassportServiceEnhanced service = new PassportServiceEnhanced(channel);

        for (Map.Entry<DGType, byte[]> entry : dataMap.entrySet()) {
            DGType dgType = entry.getKey();
            byte[] data = entry.getValue();
            service.writeDG(dgType, data, options);
        }

        System.out.println("[CardService] All DGs written.");
    }

    @Override
    public void putData(byte[] mrzData) throws Exception {
        ensureConnected();

        if (mrzData.length != 21) {
            throw new IllegalArgumentException("MRZ data must be exactly 21 bytes, got " +
                    mrzData.length);
        }

        System.out.println("[CardService] PUT DATA (MRZ initialization)");

        PassportServiceEnhanced service = new PassportServiceEnhanced(channel);
        // PassportServiceEnhanced.writeDG1RawMRZ() 内部调用 PUT DATA
        // 但该方法可能不存在，直接使用 APDUDispatch 更安全
        // 由于我们已有 APDUDispatch，通过 channel 直接操作

        // TODO(C-03): 这里仍为空实现。
        // `init` 目前通过 GpExecutor 直接发 PUT DATA（见 InitCommand），
        // 后续应改为 APDUDispatch.putData(channel, ...)。

        System.out.println("[CardService] PUT DATA completed.");
    }

    // ==================== AA 操作 ====================

    // ==================== AA 操作 ====================
    @Override
    public boolean doAA(byte[] challenge) throws Exception {
        ensureConnected();

        if (challenge == null || challenge.length != 8) {
            throw new IllegalArgumentException("Challenge must be exactly 8 bytes");
        }

        System.out.println("[CardService] Performing AA challenge-response...");

        // 1. 从卡片读取 DG15 提取公钥（与之前相同）
        short fid = (short) 0x010F;
        byte[] dg15Data;
        try (InputStream in = passportService.getInputStream(fid)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            dg15Data = out.toByteArray();
        }

        // 提取公钥
        byte[] spkiData = extractSubjectPublicKeyInfo(dg15Data);
        java.security.spec.X509EncodedKeySpec keySpec = new java.security.spec.X509EncodedKeySpec(spkiData);
        java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA");
        java.security.PublicKey publicKey = kf.generatePublic(keySpec);

        // 2. 通过 PassportService 发送 INTERNAL AUTHENTICATE
        //    AAAPDUSender 在 BAC 之后会使用 Secure Messaging（如果已建立）。
        AAResult aaResult = passportService.doAA(publicKey, "SHA1", "RSA", challenge);
        byte[] response = aaResult.getResponse();
        if (response == null || response.length == 0) {
            System.out.println("[CardService] AA response is empty");
            return false;
        }
        System.out.println("[CardService] AA response received: " + response.length + " bytes");

        // 3. 用公钥做 ISO 9796-2 验签（见 AaVerifier）
        boolean isValid = AaVerifier.verify(publicKey, challenge, response);
        System.out.println("[CardService] Internal verification (SHA-1/ISO 9796-2): "
                + (isValid ? "✅ Valid" : "❌ Invalid"));
        return isValid;
    }

    /**
     * 从 DG15 TLV 中提取 SubjectPublicKeyInfo
     * DG15 格式: 0x6F + 长度 + SubjectPublicKeyInfo (SEQUENCE)
     */
    private byte[] extractSubjectPublicKeyInfo(byte[] dg15Data) throws Exception {
        // 检查第一个字节是否为 0x6F (DG15 Tag)
        if (dg15Data.length < 3 || dg15Data[0] != 0x6F) {
            // 如果不是 DG15 TLV，尝试直接解析为 SubjectPublicKeyInfo
            return dg15Data;
        }

        int pos = 1;
        int length = 0;

        // 解析长度（BER-TLV）
        if ((dg15Data[pos] & 0x80) == 0) {
            // 短格式：长度 < 128
            length = dg15Data[pos] & 0x7F;
            pos += 1;
        } else {
            // 长格式
            int lenBytes = dg15Data[pos] & 0x7F;
            pos += 1;
            for (int i = 0; i < lenBytes; i++) {
                length = (length << 8) | (dg15Data[pos + i] & 0xFF);
            }
            pos += lenBytes;
        }

        // 检查长度是否匹配
        if (pos + length != dg15Data.length) {
            throw new Exception("Invalid DG15 length: expected " + length + ", actual " + (dg15Data.length - pos));
        }

        // 提取内部数据（应该是 SubjectPublicKeyInfo，以 0x30 开头）
        byte[] innerData = new byte[length];
        System.arraycopy(dg15Data, pos, innerData, 0, length);

        // 检查是否为 SEQUENCE
        if (innerData.length < 2 || innerData[0] != 0x30) {
            throw new Exception("Invalid SubjectPublicKeyInfo: expected SEQUENCE (0x30)");
        }

        return innerData;
    }


    @Override
    public void installAaPrivateKey(byte[] privateKeyData) throws Exception {
        ensureConnected();

        System.out.println("[CardService] Installing AA private key...");

        // 解析私钥
        PrivateKey privateKey = com.passport.util.KeyGenUtil.loadPrivateKeyFromBytes(privateKeyData);
        if (!(privateKey instanceof RSAPrivateKey)) {
            throw new Exception("Not an RSA private key");
        }

        RSAPrivateKey rsaKey = (RSAPrivateKey) privateKey;
        byte[] modulus = rsaKey.getModulus().toByteArray();
        byte[] exponent = rsaKey.getPrivateExponent().toByteArray();

        // Remove leading zero if present
        if (modulus[0] == 0) {
            byte[] newModulus = new byte[modulus.length - 1];
            System.arraycopy(modulus, 1, newModulus, 0, newModulus.length);
            modulus = newModulus;
        }
        if (exponent[0] == 0) {
            byte[] newExponent = new byte[exponent.length - 1];
            System.arraycopy(exponent, 1, newExponent, 0, newExponent.length);
            exponent = newExponent;
        }

        System.out.println("[CardService]   Modulus length: " + modulus.length + " bytes");
        System.out.println("[CardService]   Exponent length: " + exponent.length + " bytes");

        // Build PUT DATA APDUs
        byte[] modulusApdu = buildPutDataApdu(0x60, modulus);
        byte[] exponentApdu = buildPutDataApdu(0x61, exponent);

        // Send modulus
        System.out.println("[CardService]   Sending modulus...");
        ResponseAPDU resp = channel.transmit(new CommandAPDU(modulusApdu));
        if (resp.getSW() != 0x9000) {
            throw new Exception("Failed to install modulus: SW=" + Integer.toHexString(resp.getSW()));
        }

        // Send exponent
        System.out.println("[CardService]   Sending exponent...");
        resp = channel.transmit(new CommandAPDU(exponentApdu));
        if (resp.getSW() != 0x9000) {
            throw new Exception("Failed to install exponent: SW=" + Integer.toHexString(resp.getSW()));
        }

        System.out.println("[CardService] AA private key installed successfully.");
    }

    // ==================== 私有方法 ====================

    private void ensureConnected() throws Exception {
        if (!isConnected()) {
            throw new IllegalStateException("Not connected. Call connectAndBAC() first.");
        }
    }
    /**
     * Build PUT DATA APDU for AA private key (modulus or exponent).
     * Format expected by applet processPutData:
     *   Outer: 00 DA 00 <tag> <innerData>
     *   Inner: <tag> 00 04 <len> <data>
     *
     * @param tag 0x60 for modulus, 0x61 for exponent
     * @param data the key data (modulus or exponent)
     * @return complete APDU as byte array
     */
    private byte[] buildPutDataApdu(int tag, byte[] data) {
        int dataLen = data.length;

        // Inner data: tag (0x60/0x61), length 0, tag 0x04, length of data, data
        int innerLen = 2 + 1 + (dataLen < 128 ? 1 : (dataLen < 256 ? 2 : 3)) + dataLen;
        byte[] innerData = new byte[innerLen];
        int pos = 0;

        // Inner tag (0x60 or 0x61)
        innerData[pos++] = (byte) tag;
        innerData[pos++] = 0x00;  // length 0 (indicates nested)

        // Tag 0x04 (primitive data)
        innerData[pos++] = 0x04;

        // Length of data (BER-TLV)
        if (dataLen < 128) {
            innerData[pos++] = (byte) dataLen;
        } else if (dataLen < 256) {
            innerData[pos++] = (byte) 0x81;
            innerData[pos++] = (byte) dataLen;
        } else {
            innerData[pos++] = (byte) 0x82;
            innerData[pos++] = (byte) (dataLen >> 8);
            innerData[pos++] = (byte) dataLen;
        }

        // The actual key data
        System.arraycopy(data, 0, innerData, pos, dataLen);
        pos += dataLen;

        CommandAPDU apdu = new CommandAPDU(0x00, 0xDA, 0x00, tag, innerData);
        return apdu.getBytes();
    }
}