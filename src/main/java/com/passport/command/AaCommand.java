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
package com.passport.command;

import com.passport.PassportTool;
import com.passport.Project.ProjectContext;
import com.passport.enhanced.DGType;
import com.passport.service.CardService;
import com.passport.service.CardServiceImpl;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

@CommandLine.Command(
        name = "aa",
        description = "Active Authentication operations (card interaction only)",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class,
        subcommands = {
                AaCommand.AaInstall.class,
                AaCommand.AaDo.class
        }
)
public class AaCommand implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    // ==================== aa install ====================

    @CommandLine.Command(
            name = "install",
            description = "Install AA private key to card (requires init first)"
    )
    public static class AaInstall implements Runnable {

        @CommandLine.Option(
                names = {"--privkey"},
                description = "Path to AA private key DER file (default: keys/aa_private.der)"
        )
        private String privKeyPath;

        @Override
        public void run() {
            try {
                ProjectContext ctx = ProjectContext.getInstance();

                // 【关键】显式加载 BAC 参数
                ctx.loadBacParams();

                // 1. 检查是否已执行 init（检查 dg1.bin 是否存在）
                Path dg1Path = ctx.getDgPath(DGType.DG1);
                if (!Files.exists(dg1Path)) {
                    System.err.println("❌ Error: Project not initialized.");
                    System.err.println("   Please run 'passport-tool init ... --all' first.");
                    System.err.println("   (DG1 file not found: " + dg1Path + ")");
                    System.exit(1);
                    return;
                }

                // 2. 确定私钥路径
                Path keyPath;
                if (privKeyPath != null && !privKeyPath.trim().isEmpty()) {
                    keyPath = Path.of(privKeyPath);
                } else {
                    keyPath = ctx.getAaPrivateKeyPath();
                }

                if (!Files.exists(keyPath)) {
                    System.err.println("❌ Error: AA private key not found: " + keyPath);
                    System.err.println("   Please run 'passport-tool keygen --aa' first.");
                    System.exit(1);
                    return;
                }

                System.out.println("=== Install AA Private Key ===\n");
                System.out.println("Private Key: " + keyPath);
                System.out.println("Checking init status...");

                // 3. 连接卡片并认证
                System.out.println("Connecting to card...");
                CardService cardService = new CardServiceImpl(ctx);
                cardService.connectAndBAC();

                // 4. 加载并安装私钥
                byte[] keyData = Files.readAllBytes(keyPath);
                cardService.installAaPrivateKey(keyData);

                // 5. 断开连接
                cardService.disconnect();

                System.out.println("\n✅ AA private key installed successfully.");

            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
                System.exit(1);
            }
        }
    }

    // ==================== aa do ====================

    @CommandLine.Command(
            name = "do",
            description = "Perform AA challenge-response (verify card authenticity)"
    )
    public static class AaDo implements Runnable {

        @Override
        public void run() {
            try {
                ProjectContext ctx = ProjectContext.getInstance();

                // 【关键】显式加载 BAC 参数
                ctx.loadBacParams();

                System.out.println("=== AA Challenge-Response ===\n");

                // 1. 连接卡片并认证
                System.out.println("Connecting to card...");
                CardService cardService = new CardServiceImpl(ctx);
                cardService.connectAndBAC();

                // 2. 生成 8 字节随机挑战
                SecureRandom random = new SecureRandom();
                byte[] challenge = new byte[8];
                random.nextBytes(challenge);

                System.out.println("Challenge:  " + bytesToHexWithSpaces(challenge));

                // 3. 执行 AA
                //System.out.println("Performing AA...");
                //byte[] response = cardService.doAA(challenge);
                System.out.println("Performing AA...");
                boolean isValid = cardService.doAA(challenge);
                System.out.println("Signature:  " + (isValid ? "✅ Valid" : "❌ Invalid"));

              //  System.out.println("Response:   " + bytesToHexWithSpaces(response));

                // 4. 简单验证（使用公钥验证签名）
              /*  try {
                    Path pubKeyPath = ctx.getAaPublicKeyPath();
                    if (Files.exists(pubKeyPath)) {
                        java.security.PublicKey publicKey = com.passport.util.KeyGenUtil.loadPublicKey(pubKeyPath.toString());
                        //java.security.Signature sig = java.security.Signature.getInstance("SHA256withRSA");
                        java.security.Signature sig = java.security.Signature.getInstance("SHA1withRSA");
                        sig.initVerify(publicKey);
                        sig.update(challenge);
                        boolean valid = sig.verify(response);
                        System.out.println("Signature:  " + (valid ? "✅ Valid" : "❌ Invalid"));
                    } else {
                        System.out.println("Signature:  ⚠️  Skipped (public key not found: " + pubKeyPath + ")");
                    }
                } catch (Exception e) {
                    System.out.println("Signature:  ⚠️  Verification failed: " + e.getMessage());
                }
                */
                // 5. 断开连接
                cardService.disconnect();

                System.out.println("\n✅ AA completed.");

            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
                System.exit(1);
            }
        }

        private String bytesToHexWithSpaces(byte[] bytes) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < bytes.length; i++) {
                sb.append(String.format("%02X", bytes[i]));
                if (i < bytes.length - 1) {
                    sb.append(" ");
                }
            }
            return sb.toString();
        }
    }
}