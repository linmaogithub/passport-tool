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
package com.passport.mrz;

import com.passport.PassportTool;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;

@CommandLine.Command(
        name = "mrz",
        description = "Parse MRZ or BAC string and extract BAC components",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class MrzCommand implements Runnable {

    @CommandLine.Option(
            names = {"--mrz"},
            description = "MRZ string (TD1, TD2, or TD3 format)"
    )
    private String mrz;

    @CommandLine.Option(
            names = {"--mrz-file"},
            description = "Read MRZ from file"
    )
    private String mrzFile;

    @CommandLine.Option(
            names = {"--bac"},
            description = "BAC string (format: docNr,dob,doe)"
    )
    private String bac;

    @CommandLine.Option(
            names = {"--bac-file"},
            description = "Read BAC string from file"
    )
    private String bacFile;

    @CommandLine.Option(
            names = {"--save"},
            description = "Save BAC string to file"
    )
    private String save;

    @CommandLine.Option(
            names = {"--set-project"},
            description = "Save parsed BAC parameters to project (mrz.txt and bac.txt)"
    )
    private boolean setProject;

    @Override
    public void run() {
        try {
            MrzConverter converter = null;

            // 1. 根据输入类型创建 MrzConverter
            if (mrz != null && !mrz.trim().isEmpty()) {
                converter = MrzConverter.fromMrz(mrz);
                System.out.println("Input: --mrz");
            } else if (mrzFile != null && !mrzFile.trim().isEmpty()) {
                converter = MrzConverter.fromMrzFile(mrzFile);
                System.out.println("Input: --mrz-file (" + mrzFile + ")");
            } else if (bac != null && !bac.trim().isEmpty()) {
                converter = MrzConverter.fromBacString(bac);
                System.out.println("Input: --bac");
            } else if (bacFile != null && !bacFile.trim().isEmpty()) {
                converter = MrzConverter.fromBacFile(bacFile);
                System.out.println("Input: --bac-file (" + bacFile + ")");
            } else {
                // 无参数时显示帮助
                System.out.println("Usage: passport-tool mrz --mrz <MRZ> [--save <file>] [--set-project]");
                System.out.println("       passport-tool mrz --mrz-file <file> [--save <file>] [--set-project]");
                System.out.println("       passport-tool mrz --bac <BAC> [--save <file>] [--set-project]");
                System.out.println("       passport-tool mrz --bac-file <file> [--save <file>] [--set-project]");
                System.out.println();
                System.out.println("  --mrz          MRZ string (TD1, TD2, or TD3 format)");
                System.out.println("  --mrz-file     Read MRZ from file");
                System.out.println("  --bac          BAC string (format: docNr,dob,doe)");
                System.out.println("  --bac-file     Read BAC from file");
                System.out.println("  --save <file>  Save BAC string to file");
                System.out.println("  --set-project  Save BAC parameters to project (mrz.txt, bac.txt)");
                return;
            }

            // 2. 输出结果
            String bacLine = converter.toBacString();

            System.out.println();
            System.out.println("=== MRZ Parse Result ===");
            System.out.println("Document Number: " + converter.getDocumentNumber());
            System.out.println("Birth Date:      " + converter.getBirthDate());
            System.out.println("Expiry Date:     " + converter.getExpiryDate());
            System.out.println("BAC String:      " + bacLine);

            // 3. 保存到文件（--save）
            if (save != null && !save.trim().isEmpty()) {
                Path savePath = Path.of(save);
                Files.createDirectories(savePath.getParent());
                Files.write(savePath, bacLine.getBytes());
                System.out.println("✅ Saved to: " + savePath);
            }

            // 4. 保存到项目（--set-project）
            if (setProject) {
                ProjectContext ctx = ProjectContext.getInstance();
                Path workDir = ctx.getWorkDir();

                // 保存 mrz.txt
                Path mrzTxtPath = workDir.resolve("mrz.txt");
                String mrzContent = converter.getRawMrz();
                if (mrzContent == null || mrzContent.isEmpty()) {
                    // 如果是从 BAC 输入的，没有原始 MRZ，用 BAC 字符串替代
                    mrzContent = bacLine;
                }
                Files.write(mrzTxtPath, mrzContent.getBytes());

                // 保存 bac.txt
                Path bacTxtPath = workDir.resolve("bac.txt");
                Files.write(bacTxtPath, bacLine.getBytes());

                System.out.println("✅ Saved to project:");
                System.out.println("   " + mrzTxtPath);
                System.out.println("   " + bacTxtPath);

                // 重新加载项目 BAC 参数
                ctx.loadBacParams();
            }

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }
}