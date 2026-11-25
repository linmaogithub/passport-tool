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
package com.passport.lds;

import com.passport.PassportTool;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@CommandLine.Command(
        name = "export",
        aliases = {"lds-export"},
        description = "Export key groups (AA or SOD) from resources to project keys directory",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class LdsExportCommand implements Runnable {

    @CommandLine.Option(
            names = {"--aa"},
            description = "Export AA key pair (aa_private.der, aa_public.der)"
    )
    private boolean aa;

    @CommandLine.Option(
            names = {"--sod"},
            description = "Export SOD certificate and keys (sod_private.der, sod_cert.der, sod_public.der)"
    )
    private boolean sod;

    @Override
    public void run() {
        if (!aa && !sod) {
            System.err.println("Error: Please specify --aa or --sod (or both).");
            System.err.println("Usage: passport-tool lds export --aa");
            System.err.println("       passport-tool lds export --sod");
            System.err.println("       passport-tool lds export --aa --sod");
            System.exit(1);
            return;
        }

        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path keysDir = ctx.getKeysDir();

            // 确保 keys 目录存在
            if (!Files.exists(keysDir)) {
                Files.createDirectories(keysDir);
            }

            System.out.println("Exporting keys from resources to: " + keysDir);
            System.out.println();

            List<String> exported = new ArrayList<>();
            List<String> skipped = new ArrayList<>();

            if (aa) {
                exportFile("/keys/aa_private.der", keysDir.resolve("aa_private.der"), exported, skipped);
                exportFile("/keys/aa_public.der", keysDir.resolve("aa_public.der"), exported, skipped);
            }

            if (sod) {
                exportFile("/keys/sod_private.der", keysDir.resolve("sod_private.der"), exported, skipped);
                exportFile("/keys/sod_cert.der", keysDir.resolve("sod_cert.der"), exported, skipped);
                exportFile("/keys/sod_public.der", keysDir.resolve("sod_public.der"), exported, skipped);
            }

            System.out.println();
            for (String name : exported) {
                System.out.println("  ✅ " + name);
            }
            for (String name : skipped) {
                System.out.println("  ⏭️  " + name + " (skipped)");
            }

            if (exported.isEmpty() && skipped.isEmpty()) {
                System.err.println("Error: No keys were exported.");
                System.exit(1);
            } else {
                System.out.println();
                System.out.println("✅ Export completed.");
            }

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private void exportFile(String resourcePath, Path targetPath,
                            List<String> exported, List<String> skipped) {
        String fileName = targetPath.getFileName().toString();

        try (InputStream in = getClass().getResourceAsStream(resourcePath)) {
            if (in == null) {
                System.err.println("  Warning: Resource not found: " + resourcePath);
                skipped.add(fileName + " (resource missing)");
                return;
            }

            // 检查目标文件是否存在
            if (Files.exists(targetPath)) {
                System.out.print("  ⚠️  " + fileName + " already exists. Overwrite? (y/N): ");
                BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
                String answer = reader.readLine();
                if (!"y".equalsIgnoreCase(answer)) {
                    skipped.add(fileName);
                    return;
                }
            }

            Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            exported.add(fileName);

        } catch (Exception e) {
            System.err.println("  Warning: Failed to export " + fileName + ": " + e.getMessage());
            skipped.add(fileName + " (error)");
        }
    }
}