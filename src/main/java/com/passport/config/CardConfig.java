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
package com.passport.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Card configuration loader.
 * Reads GP keys, reader settings from passport-tool.json.
 * 
 * 职责：只加载全局配置文件 passport-tool.json，不包含任何业务逻辑。
 * 目录创建、密钥管理、项目路径等由 ProjectContext 负责。
 */
public class CardConfig {

    // ==================== 默认值 ====================

    // 不提供默认 GP 密钥：密钥必须由使用者在 passport-tool.json 中显式配置。
    // 公开仓库里写死密钥会让所有人的卡共用同一组密钥，也会把真实卡密钥泄露到日志/进程列表。
    private static final String DEFAULT_KEY_ENC = "";
    private static final String DEFAULT_KEY_MAC = "";
    private static final String DEFAULT_KEY_DEK = "";
    private static final int DEFAULT_READER_INDEX = 0;
    // 不内置具体读卡器型号：由 quick-starter 自动探测或用户在 passport-tool.json 中填写。
    private static final String DEFAULT_READER_NAME = "";
    private static final String DEFAULT_APPLET_AID = "A0000002471001";
    private static final String DEFAULT_WORK_DIR = ".\\release";

    // ==================== 实例字段 ====================

    private final String keyEnc;
    private final String keyMac;
    private final String keyDek;
    private final int readerIndex;
    private final String readerName;
    private final String appletAID;
    private final String workDir;

    // ==================== 单例 ====================

    private static CardConfig instance;

    public static synchronized CardConfig getInstance() {
        if (instance == null) {
            instance = new CardConfig();
        }
        return instance;
    }

    // ==================== 构造函数 ====================

    private CardConfig() {
        // 先设置默认值
        String loadedWorkDir = DEFAULT_WORK_DIR;
        String loadedKeyEnc = DEFAULT_KEY_ENC;
        String loadedKeyMac = DEFAULT_KEY_MAC;
        String loadedKeyDek = DEFAULT_KEY_DEK;
        int loadedReaderIndex = DEFAULT_READER_INDEX;
        String loadedReaderName = DEFAULT_READER_NAME;
        String loadedAppletAID = DEFAULT_APPLET_AID;

        Path configPath = Paths.get("passport-tool.json");
        if (Files.exists(configPath)) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(configPath.toFile());

                if (root.has("workDir")) {
                    loadedWorkDir = root.get("workDir").asText();
                }
                if (root.has("cardKeys")) {
                    JsonNode keys = root.get("cardKeys");
                    if (keys.has("keyEnc")) loadedKeyEnc = keys.get("keyEnc").asText();
                    if (keys.has("keyMac")) loadedKeyMac = keys.get("keyMac").asText();
                    if (keys.has("keyDek")) loadedKeyDek = keys.get("keyDek").asText();
                }
                if (root.has("readerIndex")) {
                    loadedReaderIndex = root.get("readerIndex").asInt();
                }
                if (root.has("readerName")) {
                    loadedReaderName = root.get("readerName").asText();
                }
                if (root.has("appletAID")) {
                    loadedAppletAID = root.get("appletAID").asText();
                }

                System.out.println("[CardConfig] Loaded from passport-tool.json, workDir=" + loadedWorkDir);
            } catch (Exception e) {
                System.err.println("[CardConfig] Warning: Failed to load config, using defaults");
            }
        } else {
            // 配置文件不存在，创建默认配置
            createDefaultConfig(configPath);
        }

        this.workDir = loadedWorkDir;
        this.keyEnc = loadedKeyEnc;
        this.keyMac = loadedKeyMac;
        this.keyDek = loadedKeyDek;
        this.readerIndex = loadedReaderIndex;
        this.readerName = loadedReaderName;
        this.appletAID = loadedAppletAID;
    }

    // ==================== 创建默认配置文件 ====================

    private void createDefaultConfig(Path configPath) {
        String defaultConfig = "{\n" +
                "  \"comment\": \"Passport Tool Configuration\",\n" +
                "  \"workDir\": \".\\\\release\",\n" +
                "  \"cardKeys\": {\n" +
                "    \"keyEnc\": \"" + DEFAULT_KEY_ENC + "\",\n" +
                "    \"keyMac\": \"" + DEFAULT_KEY_MAC + "\",\n" +
                "    \"keyDek\": \"" + DEFAULT_KEY_DEK + "\"\n" +
                "  },\n" +
                "  \"readerIndex\": " + DEFAULT_READER_INDEX + ",\n" +
                "  \"readerName\": \"" + DEFAULT_READER_NAME + "\",\n" +
                "  \"appletAID\": \"" + DEFAULT_APPLET_AID + "\"\n" +
                "}";

        try {
            Files.write(configPath, defaultConfig.getBytes());
            System.out.println("[CardConfig] Created default config: passport-tool.json");
        } catch (Exception e) {
            System.err.println("[CardConfig] Warning: Could not create default config file");
        }
    }

    // ==================== Getters ====================

    public String getKeyEnc() {
        return keyEnc;
    }

    public String getKeyMac() {
        return keyMac;
    }

    public String getKeyDek() {
        return keyDek;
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

    public String getWorkDir() {
        return workDir;
    }

    /**
     * @deprecated 推荐使用 getWorkDir()，此方法保留仅为兼容旧代码
     */
    @Deprecated
    public Path getReleasePath() {
        return Paths.get(workDir);
    }

    /**
     * @deprecated 推荐使用 ProjectContext.getKeysDir()，此方法保留仅为兼容旧代码
     */
    @Deprecated
    public Path getKeysPath() {
        return Paths.get(workDir, "keys");
    }

    public String[] getKeyArgs() {
        return new String[]{
                "--key-enc", keyEnc,
                "--key-mac", keyMac,
                "--key-dek", keyDek
        };
    }

    // ==================== 已删除的方法 ====================
    // initWorkDir() - 目录创建由 quick-starter 命令负责
	/**
 * @deprecated 目录创建由 quick-starter 命令负责，此方法仅为过渡期兼容
 */
	@Deprecated
	public void initWorkDir() {
		try {
			Files.createDirectories(Paths.get(workDir));
			Files.createDirectories(Paths.get(workDir, "keys"));
		} catch (Exception e) {
			System.err.println("[CardConfig] Warning: Failed to create directories: " + e.getMessage());
		}
	}
}