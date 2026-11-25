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
package com.passport.util;

import com.passport.PassportTool;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;

@CommandLine.Command(
        name = "keygen",
        description = "Generate cryptographic keys (AA or SOD)",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class KeyGenCommand implements Runnable {

    @CommandLine.Option(
            names = {"--aa"},
            description = "Generate AA (Active Authentication) RSA key pair"
    )
    private boolean aa;

    @CommandLine.Option(
            names = {"--sod"},
            description = "Generate SOD (Security Object Document) certificate"
    )
    private boolean sod;

    @Override
    public void run() {
        if (!aa && !sod) {
            System.out.println("Please specify --aa or --sod.");
            System.out.println("Usage: passport-tool keygen --aa");
            System.out.println("       passport-tool keygen --sod");
            return;
        }

        if (aa && sod) {
            System.err.println("Error: Cannot specify both --aa and --sod.");
            System.exit(1);
            return;
        }

        if (aa) {
            generateAA();
        } else if (sod) {
            generateSOD();
        }
    }

    private void generateAA() {
        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path keysDir = ctx.getKeysDir();

            Path privPath = keysDir.resolve("aa_private.der");
            Path pubPath = keysDir.resolve("aa_public.der");

            // 检查文件是否已存在
            if (Files.exists(privPath) || Files.exists(pubPath)) {
                System.err.println("Warning: AA key files already exist in " + keysDir);
                System.out.print("Overwrite? (y/N): ");
                BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
                String answer = reader.readLine();
                if (!"y".equalsIgnoreCase(answer)) {
                    System.out.println("Cancelled.");
                    return;
                }
            }

            // 确保 keys 目录存在
            if (!Files.exists(keysDir)) {
                Files.createDirectories(keysDir);
            }

            System.out.println("Target directory: " + keysDir);
            System.out.println("🔑 Generating AA RSA key pair...");

            // 调用 KeyGenUtil
            KeyGenUtil.generateAll(keysDir.toString());

            System.out.println("✅ " + privPath.getFileName());
            System.out.println("✅ " + pubPath.getFileName());
            System.out.println("AA key pair generated successfully.");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private void generateSOD() {
        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path keysDir = ctx.getKeysDir();

            Path privPath = keysDir.resolve("sod_private.der");
            Path certPath = keysDir.resolve("sod_cert.der");
            Path pubPath = keysDir.resolve("sod_public.der");

            // 检查文件是否已存在
            if (Files.exists(privPath) || Files.exists(certPath) || Files.exists(pubPath)) {
                System.err.println("Warning: SOD certificate files already exist in " + keysDir);
                System.out.print("Overwrite? (y/N): ");
                BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
                String answer = reader.readLine();
                if (!"y".equalsIgnoreCase(answer)) {
                    System.out.println("Cancelled.");
                    return;
                }
            }

            // 确保 keys 目录存在
            if (!Files.exists(keysDir)) {
                Files.createDirectories(keysDir);
            }

            System.out.println("Target directory: " + keysDir);
            System.out.println("🔑 Generating SOD certificate...");

            // 调用 CertificateUtil
            com.passport.lds.util.CertificateUtil.generateAndSaveFixedKey(keysDir.toString());

            System.out.println("✅ " + privPath.getFileName());
            System.out.println("✅ " + certPath.getFileName());
            System.out.println("✅ " + pubPath.getFileName());
            System.out.println("SOD certificate generated successfully.");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}