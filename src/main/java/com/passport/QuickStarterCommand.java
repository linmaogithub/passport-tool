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
package com.passport;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import javax.smartcardio.CardTerminal;
import javax.smartcardio.TerminalFactory;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * quick-starter - 初始化一个新的项目工作空间
 */
@CommandLine.Command(
        name = "quick-starter",
        aliases = {"quick-start", "--quick-start"},
        description = "Initialize a new project workspace",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class QuickStarterCommand implements Runnable {

    @CommandLine.Option(
            names = {"--cardkey"},
            description = "Path to key file (KEY_ENC/KEY_MAC/KEY_DEK) to import into config.json"
    )
    private String cardKeyFile;
    // 需要从资源复制的密钥文件列表
    private static final String[] KEY_FILES = {
            "aa_private.der",
            "aa_public.der",
            "sod_private.der",
            "sod_cert.der",
            "sod_public.der"
    };

    @Override
    public void run() {
        System.out.println("=== Quick Starter ===\n");
        System.out.println("Creating working environment...");

        try {
            // 1. 检查并复制 passport-tool.json
            Path globalConfig = Paths.get("passport-tool.json");
            if (!Files.exists(globalConfig)) {
                copyResource("/quickstart/passport-tool.json", globalConfig);

            } else {
                System.out.println("  Skip: passport-tool.json already exists");
            }

            // 2. 读取 workDir
            String workDirStr = readWorkDir(globalConfig);
            Path workDir = Paths.get(workDirStr);
            Path configFile = workDir.resolve("config.json");

            // 3. 创建 workDir
            if (!Files.exists(workDir)) {
                Files.createDirectories(workDir);
                System.out.println("  Created: " + workDir);
            } else {
                System.out.println("  Using: " + workDir);
            }

            // 4. 复制 release/ 下的所有文件（含 config.json）
            List<String> files = readIndexFile();
            if (files.isEmpty()) {
                System.err.println("Error: No files listed in index.txt");
                System.exit(1);
            }

            boolean hasConfigJson = false;
            for (String file : files) {
                Path destPath = workDir.resolve(file);
                if (Files.exists(destPath)) {
                    // 文件已存在，跳过
                    if (file.equals("config.json")) {
                        hasConfigJson = true;
                    }
                    continue;
                }
                String resourcePath = "/quickstart/release/" + file;
                copyResource(resourcePath, destPath);
                if (file.equals("config.json")) {
                    hasConfigJson = true;
                }
            }

            // 5. 如果 config.json 不存在（理论上不会，因为资源中有），报错
            if (!hasConfigJson) {
                System.err.println("Error: config.json not found in resources");
                System.exit(1);
            }

            // 6. 检测读卡器
            String detectedReader = detectReader();

            // 7. 复制密钥文件到 keys/ 目录
            copyKeys(workDir);

            // 8. 处理 cardKeys
            Properties keys = new Properties();
            boolean hasKeys = false;
            if (cardKeyFile != null && !cardKeyFile.trim().isEmpty()) {
                Path keyPath = Paths.get(cardKeyFile);
                if (Files.exists(keyPath)) {
                    keys.load(Files.newInputStream(keyPath));
                    hasKeys = true;
                    System.out.println("  Loaded keys from: " + cardKeyFile);
                } else {
                    System.err.println("Error: Key file not found: " + cardKeyFile);
                    System.exit(1);
                }
            }

            // 9. 更新 config.json
            updateConfigJson(configFile, detectedReader, keys);

            // 10. 输出完成提示
            System.out.println();
            System.out.println("✅ Quick start completed!");
            System.out.println("  Config: " + configFile);

            // 输出 Keys 状态
            if (hasKeys) {
                System.out.println("  Keys:   Loaded from " + cardKeyFile);
            } else {
                System.out.println("  Keys:   Empty (please manually edit " + configFile + " to add cardKeys)");
            }

            // 输出 Reader 状态
            if (detectedReader != null && !detectedReader.isEmpty()) {
                System.out.println("  Reader: " + detectedReader + " (auto-detected)");
            } else {
                System.out.println("  Reader: None detected (please manually edit " + configFile + " to set readerName and readerIndex)");
            }

            System.out.println("\nYou can now run:");
            System.out.println("  passport-tool sync");
            System.out.println("  passport-tool read --all");
            System.out.println("  passport-tool write --all");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * 读取 passport-tool.json 中的 workDir
     */
    private String readWorkDir(Path configPath) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(configPath.toFile());
        if (root.has("workDir")) {
            return root.get("workDir").asText();
        }
        return ".\\release";
    }

    /**
     * 检测读卡器
     */
    private String detectReader() {
        try {
            TerminalFactory factory = TerminalFactory.getDefault();
            List<CardTerminal> terminals = factory.terminals().list();
            if (!terminals.isEmpty()) {
                return terminals.get(0).getName();
            }
        } catch (Exception e) {
            // 忽略
        }
        return null;
    }

    /**
     * 更新 config.json（写入 reader 和 cardKeys）
     */
    private void updateConfigJson(Path configFile, String readerName, Properties keys) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(configFile.toFile());

        if (!(root instanceof ObjectNode)) {
            throw new Exception("config.json is not a JSON object");
        }
        ObjectNode node = (ObjectNode) root;

        // 更新读卡器（如果检测到）
        if (readerName != null && !readerName.isEmpty()) {
            node.put("readerName", readerName);
            node.put("readerIndex", 0);
        }

        // 更新 cardKeys（如果提供了密钥文件）
        if (!keys.isEmpty()) {
            ObjectNode keysNode = mapper.createObjectNode();
            String enc = keys.getProperty("KEY_ENC");
            String mac = keys.getProperty("KEY_MAC");
            String dek = keys.getProperty("KEY_DEK");
            if (enc != null) keysNode.put("keyEnc", enc);
            if (mac != null) keysNode.put("keyMac", mac);
            if (dek != null) keysNode.put("keyDek", dek);
            node.set("cardKeys", keysNode);
        }

        // 写回文件
        mapper.writerWithDefaultPrettyPrinter().writeValue(configFile.toFile(), node);
        System.out.println("  Updated: " + configFile);
    }

    /**
     * 读取 index.txt 文件列表
     */
    private List<String> readIndexFile() throws Exception {
        List<String> files = new ArrayList<>();
        String indexResource = "/quickstart/release/index.txt";

        try (InputStream indexIn = getClass().getResourceAsStream(indexResource)) {
            if (indexIn == null) {
                System.err.println("Error: index.txt not found in resources");
                System.exit(1);
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(indexIn))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty()) {
                        files.add(line);
                    }
                }
            }
        }
        return files;
    }

    /**
     * 从资源复制文件到目标路径
     */
    private void copyResource(String resourcePath, Path destPath) {
        try (InputStream in = getClass().getResourceAsStream(resourcePath)) {
            if (in == null) {
                System.err.println("  Warning: Resource not found: " + resourcePath);
                return;
            }
            Path parent = destPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(in, destPath, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("  Created: " + destPath);
        } catch (Exception e) {
            System.err.println("  Warning: Failed to copy " + resourcePath + ": " + e.getMessage());
        }
    }
    // ==================== 密钥复制 ====================

    /**
     * 从资源复制密钥文件到项目 keys/ 目录
     * 如果目标文件已存在，创建备份 {文件名}.bak.{时间戳}
     */
    private void copyKeys(Path workDir) throws Exception {
        Path keysDir = workDir.resolve("keys");

        // 确保 keys 目录存在
        if (!Files.exists(keysDir)) {
            Files.createDirectories(keysDir);
            System.out.println("  Created: " + keysDir);
        }

        System.out.println("  Copying keys to: " + keysDir);

        int copiedCount = 0;
        int skippedCount = 0;

        for (String fileName : KEY_FILES) {
            String resourcePath = "/keys/" + fileName;
            Path targetPath = keysDir.resolve(fileName);

            // 如果目标文件已存在，创建备份
            if (Files.exists(targetPath)) {
                String timestamp = LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
                Path backupPath = keysDir.resolve(fileName + ".bak." + timestamp);
                Files.copy(targetPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("    Backup: " + backupPath.getFileName());
            }

            // 从资源复制（覆盖）。公开构建默认不携带密钥，缺失是预期行为。
            try (InputStream in = getClass().getResourceAsStream(resourcePath)) {
                if (in == null) {
                    skippedCount++;
                    continue;
                }
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("    Created: " + fileName);
                copiedCount++;
            } catch (Exception e) {
                System.err.println("    Warning: Failed to copy " + fileName + ": " + e.getMessage());
                skippedCount++;
            }
        }

        if (copiedCount > 0) {
            System.out.println("  Keys copied: " + copiedCount + " files");
        }
        if (copiedCount == 0 && skippedCount > 0) {
            System.out.println("  No bundled test keys (expected for public builds).");
            System.out.println("  Generate your own before writing DG15/SOD:");
            System.out.println("    passport-tool keygen --aa");
            System.out.println("    passport-tool keygen --sod");
        }
    }
}