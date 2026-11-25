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

import com.passport.enhanced.DGType;
import com.passport.lds.builder.DG11Builder;
import com.passport.lds.parser.DG1Parser;
import com.passport.lds.parser.DG11Parser;
import com.passport.lds.parser.DG2Parser;
import com.passport.lds.parser.SODParser;
import com.passport.lds.model.DG2Info;
import com.passport.lds.model.DG11Info;
import com.passport.lds.model.SODInfo;
import com.passport.Project.ProjectContext;
import com.passport.util.HashUtil;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@CommandLine.Command(
        name = "sync",
        description = "Synchronize project data files: generate derived files and update hash",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class

)
public class SyncCommand implements Runnable {

    @CommandLine.Option(
            names = {"--clear"},
            description = "Delete all generated files (bac.txt, dg2.jpg, dg11.txt, dg_hashes.txt, ef.com.txt, sync_report.txt)"

    )
    private boolean clear;
    @Override
    public void run() {
        if (clear) {
            runClear();
            return;
        }
        System.out.println("=== Sync ===\n");
        System.out.println("Synchronizing project data files...");

        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path workDir = ctx.getWorkDir();

            if (!Files.exists(workDir)) {
                System.err.println("Error: Project directory not found: " + workDir);
                System.err.println("Run 'passport-tool quick-starter' first.");
                System.exit(1);
                return;
            }

            // 1. 同步数据文件
            syncDg1MrzBac(workDir);
            syncDg2Image(workDir);
            syncDg11(workDir);
            syncEfcomTxt(workDir);
            syncHashes(workDir);

            // 2. 生成数据摘要报告
            generateSyncReport(workDir);

            System.out.println("\n✅ Sync completed!");
            System.out.println("  Report: " + workDir.resolve("sync_report.txt"));

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== 同步方法 ====================

    private void syncDg1MrzBac(Path workDir) throws Exception {
        Path dg1Path = workDir.resolve("dg1.bin");
        Path mrzPath = workDir.resolve("mrz.txt");
        Path bacPath = workDir.resolve("bac.txt");

        // 如果 mrz.txt 存在，由 mrz.txt 生成 bac.txt
        if (Files.exists(mrzPath)) {
            String mrz = new String(Files.readAllBytes(mrzPath)).trim().replaceAll("\\s+", "");
            String bac = extractBac(mrz);
            if (!bac.isEmpty()) {
                Files.write(bacPath, bac.getBytes());
                System.out.println("  Generated: bac.txt (from mrz.txt)");
            }
            // mrz.txt 存在时，不再从 dg1.bin 修改它
            return;
        }

        // mrz.txt 不存在时，尝试从 dg1.bin 生成 mrz.txt
        if (Files.exists(dg1Path)) {
            String mrz = DG1Parser.parseMrz(dg1Path);
            Files.write(mrzPath, mrz.getBytes());
            System.out.println("  Generated: mrz.txt (from dg1.bin)");

            // 然后从新生成的 mrz.txt 生成 bac.txt
            String bac = extractBac(mrz);
            if (!bac.isEmpty()) {
                Files.write(bacPath, bac.getBytes());
                System.out.println("  Generated: bac.txt (from mrz.txt)");
            }
            return;
        }

        // dg1.bin 和 mrz.txt 都不存在
        System.out.println("  Skip: DG1/MRZ not found");
    }

    private void syncDg2Image(Path workDir) throws Exception {
        Path dg2Path = workDir.resolve("dg2.bin");
        Path jpgPath = workDir.resolve("dg2.jpg");

        if (Files.exists(dg2Path) && !Files.exists(jpgPath)) {
            DG2Parser.toJpg(dg2Path.toString(), jpgPath.toString());
            System.out.println("  Generated: dg2.jpg (from dg2.bin)");
        }
    }

    private void syncDg11(Path workDir) throws Exception {
        Path dg11BinPath = workDir.resolve("dg11.bin");
        Path dg11TxtPath = workDir.resolve("dg11.txt");

        if (Files.exists(dg11BinPath) && !Files.exists(dg11TxtPath)) {
            byte[] data = Files.readAllBytes(dg11BinPath);
            var info = DG11Parser.parse(data);
            List<String> lines = new ArrayList<>();
            lines.add("PinyinName=" + info.getPinyinName());
            lines.add("ChineseName=" + info.getChineseName());
            Files.write(dg11TxtPath, lines);
            System.out.println("  Generated: dg11.txt (from dg11.bin)");
        }

        if (Files.exists(dg11TxtPath) && !Files.exists(dg11BinPath)) {
            DG11Builder.buildFromTxtToFile(dg11TxtPath, dg11BinPath);
            System.out.println("  Generated: dg11.bin (from dg11.txt)");
        }
    }

    private void syncEfcomTxt(Path workDir) throws Exception {
        Path efcomBinPath = workDir.resolve("ef.com.bin");
        Path efcomTxtPath = workDir.resolve("ef.com.txt");

        if (Files.exists(efcomBinPath) && !Files.exists(efcomTxtPath)) {
            byte[] data = Files.readAllBytes(efcomBinPath);
            var info = com.passport.lds.parser.EFCOMParser.parse(data);

            List<String> lines = new ArrayList<>();
            lines.add("============================================================");
            lines.add("EF.COM 内容说明 / EF.COM Content Description");
            lines.add("============================================================");
            lines.add("生成时间 / Generated: " + LocalDateTime.now());
            lines.add("由 / By: passport-tool sync");
            lines.add("此文件仅供参考，不可用于回写 / This file is for reference only, DO NOT write back");
            lines.add("============================================================");
            lines.add("");
            lines.add("LDS 版本 / LDS Version: " + info.getLdsVersion());
            lines.add("Unicode 版本 / Unicode Version: " + info.getUnicodeVersion());
            lines.add("");
            lines.add("Present Tags (目录列表 / Tag List):");
            lines.add("------------------------------------------------------------");
            lines.add("  标签 / Tag  说明 / Description                        文件 / File");
            for (int tag : info.getPresentTags()) {
                String desc = info.getTagDescription(tag);
                String file = getTagFileName(tag);
                lines.add(String.format("  0x%02X        %-30s [%s]", tag, desc, file));
            }
            lines.add("------------------------------------------------------------");
            lines.add("");
            lines.add("============================================================");
            lines.add("文件结尾 / End of File");
            lines.add("============================================================");

            Files.write(efcomTxtPath, lines);
            System.out.println("  Generated: ef.com.txt (from ef.com.bin)");
        }
    }

    private void syncHashes(Path workDir) throws Exception {
        Path hashPath = workDir.resolve("dg_hashes.txt");
        List<String> lines = HashUtil.generateDgHashLines(workDir);

        if (lines.isEmpty()) {
            System.out.println("  Skip: No DG files found for hashing");
            return;
        }

        if (Files.exists(hashPath)) {
            List<String> existing = Files.readAllLines(hashPath);
            if (existing.equals(lines)) {
                System.out.println("  Skip: dg_hashes.txt already up to date");
                return;
            }
        }

        HashUtil.writeHashLines(lines, hashPath);
        System.out.println("  Updated: dg_hashes.txt (" + lines.size() + " DG entries)");
    }

    // ==================== 报告生成 ====================

    private void generateSyncReport(Path workDir) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add("============================================================");
        lines.add("Passport Data Summary Report");
        lines.add("============================================================");
        lines.add("Timestamp: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        lines.add("Project:   " + workDir);
        lines.add("");

        // DG1
        lines.add("============================================================");
        lines.add("DG1 (MRZ)");
        lines.add("============================================================");
        Path dg1Path = workDir.resolve("dg1.bin");
        if (Files.exists(dg1Path)) {
            try {
                String mrz = DG1Parser.parseMrz(dg1Path);
                String cleaned = mrz.replaceAll("\\s+", "");
                if (cleaned.length() >= 30) {
                    lines.add("Document Number: " + cleaned.substring(2, 11));
                    lines.add("Birth Date:      " + cleaned.substring(21, 27));
                    lines.add("Expiry Date:     " + cleaned.substring(13, 19));
                    lines.add("MRZ (TD3):       " + cleaned.substring(0, Math.min(44, cleaned.length())) + "...");
                } else {
                    lines.add("MRZ:             " + mrz);
                }
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // DG2
        lines.add("============================================================");
        lines.add("DG2 (Face Image)");
        lines.add("============================================================");
        Path dg2Path = workDir.resolve("dg2.bin");
        if (Files.exists(dg2Path)) {
            try {
                DG2Info info = DG2Parser.parse(dg2Path.toString());
                lines.add("Format:          JPEG");
                lines.add("Dimensions:      " + info.getWidth() + " x " + info.getHeight() + " pixels");
                lines.add("Image Size:      " + info.getImageLength() + " bytes");
                Path jpgPath = workDir.resolve("dg2.jpg");
                lines.add("File:            " + (Files.exists(jpgPath) ? "dg2.jpg" : "dg2.bin (not extracted)"));
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // DG11
        lines.add("============================================================");
        lines.add("DG11 (Additional Personal Data)");
        lines.add("============================================================");
        Path dg11Path = workDir.resolve("dg11.bin");
        if (Files.exists(dg11Path)) {
            try {
                byte[] data = Files.readAllBytes(dg11Path);
                DG11Info info = DG11Parser.parse(data);
                lines.add("Pinyin Name:     " + (info.getPinyinName() != null ? info.getPinyinName() : "(empty)"));
                lines.add("Chinese Name:    " + (info.getChineseName() != null ? info.getChineseName() : "(empty)"));
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // DG15
        lines.add("============================================================");
        lines.add("DG15 (Active Authentication)");
        lines.add("============================================================");
        Path dg15Path = workDir.resolve("dg15.bin");
        if (Files.exists(dg15Path)) {
            lines.add("File:            dg15.bin (" + Files.size(dg15Path) + " bytes)");
            lines.add("Public Key:      RSA (from DG15 file)");
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // SOD
        lines.add("============================================================");
        lines.add("SOD (Security Object Document)");
        lines.add("============================================================");
        Path sodPath = workDir.resolve("sod.bin");
        if (Files.exists(sodPath)) {
            try {
                SODInfo info = SODParser.parse(sodPath.toString());
                lines.add("Digest Algorithm:  " + info.getDigestAlgorithm());
                lines.add("Signature Algorithm: " + info.getSignatureAlgorithm());
                if (info.getCertificate() != null) {
                    lines.add("Certificate:       " + info.getCertificate().getSubjectX500Principal().toString().substring(0, Math.min(60, info.getCertificate().getSubjectX500Principal().toString().length())));
                    lines.add("Valid From:        " + info.getCertificate().getNotBefore());
                    lines.add("Valid To:          " + info.getCertificate().getNotAfter());
                } else {
                    lines.add("Certificate:       NOT FOUND");
                }
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // Hashes
        lines.add("============================================================");
        lines.add("Data Group Hashes");
        lines.add("============================================================");
        Path hashPath = workDir.resolve("dg_hashes.txt");
        if (Files.exists(hashPath)) {
            List<String> hashLines = Files.readAllLines(hashPath);
            if (hashLines.isEmpty()) {
                lines.add("(No hashes generated)");
            } else {
                for (String line : hashLines) {
                    String[] parts = line.split(" ", 2);
                    if (parts.length == 2) {
                        lines.add(parts[0] + "  " + parts[1]);
                    } else {
                        lines.add(line);
                    }
                }
            }
        } else {
            lines.add("Status: NOT FOUND (run sync to generate)");
        }
        lines.add("");

        // Summary
        lines.add("============================================================");
        lines.add("Summary");
        lines.add("============================================================");
        long dgCount = Files.list(workDir)
                .filter(p -> p.getFileName().toString().matches("dg[0-9]+\\.bin"))
                .count();
        lines.add("Total DGs:        " + dgCount);
        lines.add("Images:           " + (Files.exists(workDir.resolve("dg2.jpg")) ? "1 (dg2.jpg)" : "0"));
        lines.add("Status:           " + (dgCount > 0 ? "✅ DATA READY" : "⚠️ NO DATA FOUND"));
        lines.add("============================================================");

        // Write report
        Path reportPath = workDir.resolve("sync_report.txt");
        Files.write(reportPath, lines);
        System.out.println("  Generated: sync_report.txt");
    }

    // ==================== 工具方法 ====================

    private String extractBac(String mrz) {
        String cleaned = mrz.replaceAll("\\s+", "");
        if (cleaned.length() >= 30) {
            String docNr = cleaned.substring(2, 11);
            String dob = cleaned.substring(21, 27);
            String doe = cleaned.substring(13, 19);
            return docNr + "," + dob + "," + doe;
        }
        return "";
    }

    private String getTagFileName(int tag) {
        switch (tag) {
            case 0x60: return "dg1.bin";
            case 0x61: return "dg2.bin";
            case 0x6B: return "dg11.bin";
            case 0x6C: return "dg12.bin";
            case 0x6F: return "dg15.bin";
            case 0x75: return "不存在，保留结构占位";
            case 0x77: return "sod.bin";
            default: return "未知";
        }
    }
    private void runClear() {
        System.out.println("=== Sync --clear ===\n");
        System.out.println("Clearing generated files...");

        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path workDir = ctx.getWorkDir();

            if (!Files.exists(workDir)) {
                System.out.println("  Project directory not found: " + workDir);
                return;
            }

            String[] generatedFiles = {
                    "bac.txt",
                    "dg2.jpg",
                    "dg11.txt",
                    "dg_hashes.txt",
                    "ef.com.txt",
                    "sync_report.txt"
            };

            int deletedCount = 0;
            for (String fileName : generatedFiles) {
                Path filePath = workDir.resolve(fileName);
                if (Files.exists(filePath)) {
                    Files.delete(filePath);
                    System.out.println("  Deleted: " + fileName);
                    deletedCount++;
                }
            }

            if (deletedCount == 0) {
                System.out.println("  No generated files found to delete.");
            } else {
                System.out.println("\n✅ Cleared " + deletedCount + " file(s)");
            }

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

}