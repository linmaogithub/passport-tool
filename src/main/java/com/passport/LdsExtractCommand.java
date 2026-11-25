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
import com.passport.enhanced.DGType;
import com.passport.lds.parser.DG2Parser;
import com.passport.lds.model.DG2Info;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;

@CommandLine.Command(
        name = "extract",
        aliases = {"lds-extract"},
        description = "Extract image from DG2 file",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class LdsExtractCommand implements Runnable {

    @CommandLine.Option(
            names = {"--dg2"},
            description = "Extract image from DG2 (required)"
    )
    private boolean dg2;

    @CommandLine.Option(
            names = {"--input-file"},
            description = "Input DG2 file path (default: release/dg2.bin)"
    )
    private String inputFile;

    @Override
    public void run() {
        if (!dg2) {
            System.err.println("Error: --dg2 is required.");
            System.err.println("Usage: passport-tool lds extract --dg2 [--input-file <path>]");
            System.exit(1);
            return;
        }

        try {
            ProjectContext ctx = ProjectContext.getInstance();

            // 确定输入路径
            Path inputPath;
            if (inputFile != null && !inputFile.trim().isEmpty()) {
                inputPath = Path.of(inputFile);
            } else {
                inputPath = ctx.getDgPath(DGType.DG2);
            }

            if (!Files.exists(inputPath)) {
                System.err.println("Error: File not found: " + inputPath);
                System.exit(1);
                return;
            }

            // 输出路径固定为 release/dg2.jpg
            Path outputPath = ctx.getWorkDir().resolve("dg2.jpg");

            System.out.println("=== Extract DG2 ===\n");
            System.out.println("Input:  " + inputPath);
            System.out.println("Output: " + outputPath);

            // 解析 DG2 获取信息
            DG2Info info = DG2Parser.parse(inputPath.toString());

            // 提取图片
            DG2Parser.toJpg(inputPath.toString(), outputPath.toString());

            System.out.println("Image Format: JPEG");
            System.out.println("Width:  " + info.getWidth() + " pixels");
            System.out.println("Height: " + info.getHeight() + " pixels");
            System.out.println();
            System.out.println("✅ Extracted successfully.");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}