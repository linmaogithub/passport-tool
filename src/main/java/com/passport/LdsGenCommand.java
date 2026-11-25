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
import com.passport.lds.builder.DG11Builder;
import com.passport.lds.builder.DG1Builder;
import com.passport.lds.builder.DG2Builder;
import com.passport.lds.builder.EFCOMBuilder;
import com.passport.lds.builder.SODBuilder;
import com.passport.lds.model.DG2Info;
import com.passport.lds.parser.DG2Parser;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

@CommandLine.Command(
        name = "gen",
        aliases = {"lds-gen"},
        description = "Generate DG files from data sources",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class LdsGenCommand implements Runnable {

    @CommandLine.Option(names = {"--dg1"}, description = "Generate DG1 from dg1.txt or mrz.txt")
    private boolean dg1;

    @CommandLine.Option(names = {"--dg2"}, description = "Generate DG2 from image (auto-detect dg2.jpg/dg2.jp2)")
    private boolean dg2;

    @CommandLine.Option(names = {"--dg11"}, description = "Generate DG11 from dg11.txt")
    private boolean dg11;

    @CommandLine.Option(names = {"--dg15"}, description = "Generate DG15 from AA public key (keys/aa_public.der -> dg15.bin)")
    private boolean dg15;

    @CommandLine.Option(names = {"--efcom"}, description = "Generate EF.COM from resources")
    private boolean efcom;

    @CommandLine.Option(names = {"--sod"}, description = "Generate SOD from DG files in release/")
    private boolean sod;

    @CommandLine.Option(names = {"--input"}, description = "Input file path (for --dg2)")
    private String input;

    @CommandLine.Option(names = {"--quality"}, description = "JPEG quality 0.0-1.0 (for --dg2, default: 1.0)")
    private double quality = 1.0;

    @Override
    public void run() {
        // 检查互斥
        long count = (dg1 ? 1 : 0) + (dg2 ? 1 : 0) + (dg11 ? 1 : 0) +
                (efcom ? 1 : 0) + (sod ? 1 : 0) +  (dg15 ? 1 : 0);

        if (count == 0) {
            System.err.println("Error: Please specify one of --dg1, --dg2, --dg11, --efcom, or --sod");
            System.err.println("Usage: passport-tool lds gen --dg1");
            System.err.println("       passport-tool lds gen --dg2 [--input <path>] [--quality 0.0-1.0]");
            System.err.println("       passport-tool lds gen --dg11");
            System.err.println("       passport-tool lds gen --dg15");
            System.err.println("       passport-tool lds gen --efcom");
            System.err.println("       passport-tool lds gen --sod");
            System.exit(1);
            return;
        }

        if (count > 1) {
            System.err.println("Error: Please specify only one of --dg1, --dg2, --dg11, --efcom, or --sod");
            System.exit(1);
            return;
        }

        // 验证 quality
        if (quality < 0.0 || quality > 1.0) {
            System.err.println("Error: --quality must be between 0.0 and 1.0");
            System.exit(1);
            return;
        }

        try {
            if (dg1) {
                generateDg1();
            } else if (dg2) {
                generateDg2();
            } else if (dg11) {
                generateDg11();
            } else if (efcom) {
                generateEfcom();
            } else if (sod) {
                generateSod();
            } else if (dg15) {
                generateDg15();
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== DG1 ====================

    private void generateDg1() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path workDir = ctx.getWorkDir();
        Path dg1TxtPath = workDir.resolve("dg1.txt");
        Path mrzTxtPath = workDir.resolve("mrz.txt");
        Path dg1BinPath = workDir.resolve("dg1.bin");

        Path source;
        if (Files.exists(dg1TxtPath)) {
            source = dg1TxtPath;
        } else if (Files.exists(mrzTxtPath)) {
            source = mrzTxtPath;
        } else {
            System.err.println("❌ Error: neither dg1.txt nor mrz.txt found in " + workDir);
            System.err.println("   DG1 requires a full 88-char TD3 or 90-char China MRZ.");
            System.exit(1);
            return;
        }

        System.out.println("Input:  " + source);
        System.out.println("Output: " + dg1BinPath);
        generateDg1FromTxt(source, dg1BinPath);
        System.out.println("✅ DG1 generated successfully.");
    }

    private void generateDg1FromTxt(Path txtPath, Path binPath) throws Exception {
        String content = Files.readString(txtPath, java.nio.charset.StandardCharsets.US_ASCII).trim();
        byte[] dg1 = DG1Builder.buildFromRawMrz(content);
        Files.write(binPath, dg1);
        System.out.println("   DG1 TLV: " + dg1.length + " bytes (tag 0x61, 0x5F1F)");
    }

    // ==================== DG2 ====================

    private void generateDg2() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path workDir = ctx.getWorkDir();
        Path outputPath = workDir.resolve("dg2.bin");

        // 确定输入路径
        Path inputPath = null;
        if (input != null && !input.trim().isEmpty()) {
            inputPath = Path.of(input);
            if (!Files.exists(inputPath)) {
                System.err.println("Error: Input file not found: " + inputPath);
                System.exit(1);
                return;
            }
            System.out.println("Input: " + inputPath);
        } else {
            // 自动查找 release/dg2.jpg 或 release/dg2.jp2
            Path jpgPath = workDir.resolve("dg2.jpg");
            Path jp2Path = workDir.resolve("dg2.jp2");
            if (Files.exists(jpgPath)) {
                inputPath = jpgPath;
                System.out.println("Auto-detected: " + inputPath);
            } else if (Files.exists(jp2Path)) {
                inputPath = jp2Path;
                System.out.println("Auto-detected: " + inputPath + " (JPEG2000)");
            } else {
                System.err.println("Error: No image found in release/");
                System.err.println("  Please place dg2.jpg or dg2.jp2 in release/");
                System.err.println("  or specify --input <path>");
                System.exit(1);
                return;
            }
        }

        System.out.println("Quality: " + quality);
        System.out.println("Output: " + outputPath);

        // 调用 DG2Builder
        DG2Builder.fromJpgToFile(inputPath.toString(), outputPath.toString(), quality);

        // 解析生成的文件显示信息
        DG2Info info = DG2Parser.parse(outputPath.toString());
        System.out.println("Image: " + info.getWidth() + " x " + info.getHeight() + " pixels");
        System.out.println("DG2 size: " + info.getImageLength() + " bytes");
        System.out.println();
        System.out.println("✅ DG2 generated successfully.");
    }

    // ==================== DG11 ====================

    private void generateDg11() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path workDir = ctx.getWorkDir();
        Path txtPath = workDir.resolve("dg11.txt");
        Path binPath = workDir.resolve("dg11.bin");

        if (!Files.exists(txtPath)) {
            System.err.println("Error: dg11.txt not found in release/");
            System.err.println("  Please create release/dg11.txt with format:");
            System.err.println("  PinyinName=ZHANG SAN");
            System.err.println("  ChineseName=张三");
            System.exit(1);
            return;
        }

        System.out.println("Input:  " + txtPath);
        System.out.println("Output: " + binPath);

        DG11Builder.buildFromTxtToFile(txtPath, binPath);
        System.out.println("✅ DG11 generated successfully.");
    }

    // ==================== DG15 ====================
    private void generateDg15() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path workDir = ctx.getWorkDir();
        Path pubKeyPath = ctx.getAaPublicKeyPath();
        Path outputPath = workDir.resolve("dg15.bin");

        // 检查公钥是否存在
        if (!Files.exists(pubKeyPath)) {
            System.err.println("❌ Error: AA public key not found: " + pubKeyPath);
            System.err.println("   Please run 'passport-tool keygen --aa' first.");
            System.exit(1);
            return;
        }

        System.out.println("=== Generate DG15 ===\n");
        System.out.println("Public Key: " + pubKeyPath);
        System.out.println("Output:     " + outputPath);

        // 加载公钥
        java.security.PublicKey publicKey = com.passport.util.KeyGenUtil.loadPublicKey(pubKeyPath.toString());

        // 生成 DG15
        byte[] dg15Data = com.passport.util.KeyGenUtil.generateDG15(publicKey);

        // 保存
        Files.createDirectories(workDir);
        Files.write(outputPath, dg15Data);

        System.out.println("\nSize: " + dg15Data.length + " bytes");
        System.out.println("✅ DG15 generated successfully.");
    }

    // ==================== EF.COM ====================

    private void generateEfcom() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path workDir = ctx.getWorkDir();
        Path outputPath = workDir.resolve("ef.com.bin");

        // 扫描 workDir 下实际存在的 DG，按 ICAO 9303 tag 生成 EF.COM
        EFCOMBuilder.generateFromDirectory(workDir.toString(), outputPath.toString());
        System.out.println("✅ Generated: ef.com.bin -> " + outputPath);
    }

    // ==================== SOD ====================

    private void generateSod() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path workDir = ctx.getWorkDir();
        Path outputPath = workDir.resolve("sod.bin");

        System.out.println("Scanning release/ for DG files...");

        // 构建 DG 文件映射
        Map<Integer, String> dgFiles = new HashMap<>();
        String[] dgNames = {"dg1", "dg2", "dg11", "dg12", "dg15"};
        int[] dgNumbers = {1, 2, 11, 12, 15};

        for (int i = 0; i < dgNames.length; i++) {
            Path dgPath = workDir.resolve(dgNames[i] + ".bin");
            if (Files.exists(dgPath)) {
                dgFiles.put(dgNumbers[i], dgPath.toString());
                System.out.println("  Found: " + dgNames[i] + ".bin (" + Files.size(dgPath) + " bytes)");
            } else {
                System.out.println("  Skip:  " + dgNames[i] + ".bin (not found)");
            }
        }

        if (dgFiles.isEmpty()) {
            System.err.println("Error: No DG files found in release/");
            System.err.println("  Please generate DG files first.");
            System.exit(1);
            return;
        }

        System.out.println("\nGenerating SOD...");
        SODBuilder.buildToFile(dgFiles, outputPath.toString(), ctx.getKeysDir());

        System.out.println("Output: " + outputPath + " (" + Files.size(outputPath) + " bytes)");
        System.out.println("✅ SOD generated successfully.");
    }
}