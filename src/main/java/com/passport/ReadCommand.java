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
import com.passport.lds.parser.DG2Parser;
import com.passport.lds.parser.DG11Parser;
import com.passport.lds.parser.DG12Parser;
import com.passport.lds.parser.DG15Parser;
import com.passport.lds.parser.EFCOMParser;
import com.passport.lds.parser.SODParser;
import com.passport.lds.model.DG2Info;
import com.passport.lds.model.DG11Info;
import com.passport.lds.model.DG12Info;
import com.passport.lds.model.DG15Info;
import com.passport.lds.model.EFCOMInfo;
import com.passport.lds.model.SODInfo;
import com.passport.Project.ProjectContext;
import com.passport.service.CardService;
import com.passport.service.CardServiceImpl;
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
        name = "read",
        description = "Read ePassport data from card",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class ReadCommand implements Runnable {

    @CommandLine.Option(
            names = {"--all"},
            description = "Read all data groups"
    )
    private boolean all;

    @CommandLine.Option(
            names = {"--dg1"},
            description = "Read DG1 (MRZ data)"
    )
    private boolean dg1;

    @CommandLine.Option(
            names = {"--dg2"},
            description = "Read DG2 (face image)"
    )
    private boolean dg2;

    @CommandLine.Option(
            names = {"--dg11"},
            description = "Read DG11 (additional personal data)"
    )
    private boolean dg11;

    @CommandLine.Option(
            names = {"--dg12"},
            description = "Read DG12 (additional document data)"
    )
    private boolean dg12;

    @CommandLine.Option(
            names = {"--dg15"},
            description = "Read DG15 (active authentication public key)"
    )
    private boolean dg15;

    @CommandLine.Option(
            names = {"--sod"},
            description = "Read SOD (security object document)"
    )
    private boolean sod;

    @CommandLine.Option(
            names = {"--efcom"},
            description = "Read EF.COM (common data)"
    )
    private boolean efcom;

    @CommandLine.Option(
            names = {"--no-sync"},
            description = "Skip post-processing (image extraction, hash, report)"
    )
    private boolean noSync;

    @CommandLine.Option(
            names = {"--clear"},
            description = "Delete all read-generated files"
    )
    private boolean clear;

    @Override
    public void run() {
        if (clear) {
            runClear();
            return;
        }

        // 统计选中的 DG 选项
        long count = (all ? 1 : 0) + (dg1 ? 1 : 0) + (dg2 ? 1 : 0) +
                (dg11 ? 1 : 0) + (dg12 ? 1 : 0) + (dg15 ? 1 : 0) +
                (sod ? 1 : 0) + (efcom ? 1 : 0);

        if (count == 0) {
            System.err.println("Error: Please specify --all or a specific DG to read.");
            System.err.println("Usage: passport-tool read --all");
            System.err.println("       passport-tool read --dg1");
            System.err.println("       passport-tool read --dg2");
            System.err.println("       ...");
            System.exit(1);
            return;
        }

        if (count > 1) {
            System.err.println("Error: Please specify only one of --all or a specific DG.");
            System.exit(1);
            return;
        }

        // 验证 --no-sync 只在 --all 时有效
        if (noSync && !all) {
            System.err.println("Warning: --no-sync only applies to --all, ignoring.");
        }

        try {
            System.out.println("=== Read ===\n");

            ProjectContext ctx = ProjectContext.getInstance();
            CardService cardService = new CardServiceImpl(ctx);

            System.out.println("Connecting to card...");
            cardService.connectAndBAC();
            System.out.println("BAC successful!\n");

            if (all) {
                readAll(cardService, ctx);
            } else {
                readSingle(cardService, ctx);
            }

            cardService.disconnect();
            System.out.println("\n✅ Read completed successfully.");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== 读取所有 DG ====================

    private void readAll(CardService cardService, ProjectContext ctx) throws Exception {
        System.out.println("Reading all data groups...");

        DGType[] allDGs = {
                DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12,
                DGType.DG15, DGType.SOD, DGType.COM
        };

        List<String> savedFiles = new ArrayList<>();
        byte[] sodData = null;

        for (DGType dgType : allDGs) {
            try {
                byte[] data = cardService.readDG(dgType);
                if (data == null || data.length == 0) {
                    System.out.println("  " + dgType.getDisplayName() + ": EMPTY");
                    continue;
                }

                String fileName = getReadFileName(dgType);
                Path outputPath = ctx.getWorkDir().resolve(fileName);
                Files.write(outputPath, data);
                savedFiles.add(fileName);

                if (dgType == DGType.SOD) {
                    sodData = data;
                }

                System.out.println("  " + dgType.getDisplayName() + ": " + data.length + " bytes -> " + fileName);

            } catch (Exception e) {
                System.out.println("  " + dgType.getDisplayName() + ": SKIP - " + e.getMessage());
            }
        }

        // Post-processing (skip if --no-sync)
        if (!noSync) {
            System.out.println("\nPost-processing...");
            postProcess(ctx, sodData);
        }

        System.out.println("\nSaved " + savedFiles.size() + " files to: " + ctx.getWorkDir());
        if (!noSync) {
            System.out.println("  Report: read_report.txt");
            System.out.println("  Hashes: read_dg_hashes.txt");
            if (Files.exists(ctx.getWorkDir().resolve("read_dg2.jpg"))) {
                System.out.println("  Image: read_dg2.jpg");
            }
        }
        System.out.println("\nYou can now compare hashes:");
        System.out.println("  fc release\\dg_hashes.txt release\\read_dg_hashes.txt");
    }

    // ==================== 读取单个 DG ====================

    private void readSingle(CardService cardService, ProjectContext ctx) throws Exception {
        DGType dgType = getSelectedDGType();
        if (dgType == null) {
            System.err.println("Error: Unsupported DG type");
            System.exit(1);
            return;
        }

        System.out.println("Reading " + dgType.getDisplayName() + "...");

        byte[] data = cardService.readDG(dgType);
        if (data == null || data.length == 0) {
            System.err.println("  " + dgType.getDisplayName() + ": EMPTY or not found");
            return;
        }

        String fileName = getReadFileName(dgType);
        Path outputPath = ctx.getWorkDir().resolve(fileName);
        Files.write(outputPath, data);

        System.out.println("  " + dgType.getDisplayName() + ": " + data.length + " bytes -> " + fileName);

        // SOD 特殊处理：自动生成哈希文件
        if (dgType == DGType.SOD) {
            try {
                SODInfo sodInfo = SODParser.parse(data);
                Map<Integer, byte[]> hashes = sodInfo.getHashes();
                if (hashes != null && !hashes.isEmpty()) {
                    List<String> hashLines = new ArrayList<>();
                    for (Map.Entry<Integer, byte[]> entry : hashes.entrySet()) {
                        String dgName = tagToDgName(entry.getKey());
                        String hashHex = HashUtil.hashToString(entry.getValue());
                        hashLines.add(dgName + " " + hashHex);
                    }
                    Path hashPath = ctx.getWorkDir().resolve("read_dg_hashes.txt");
                    Files.write(hashPath, hashLines);
                    System.out.println("  Generated: read_dg_hashes.txt (" + hashLines.size() + " entries)");
                }
            } catch (Exception e) {
                System.out.println("  Warning: Failed to generate hashes from SOD: " + e.getMessage());
            }
        }
    }

    // ==================== 后处理（仅 --all） ====================

    private void postProcess(ProjectContext ctx, byte[] sodData) throws Exception {
        Path workDir = ctx.getWorkDir();

        // 1. 解出图片（从 read_dg2.bin）
        Path readDg2Path = workDir.resolve("read_dg2.bin");
        Path readDg2JpgPath = workDir.resolve("read_dg2.jpg");
        if (Files.exists(readDg2Path) && !Files.exists(readDg2JpgPath)) {
            try {
                DG2Parser.toJpg(readDg2Path.toString(), readDg2JpgPath.toString());
                System.out.println("  Extracted: read_dg2.jpg (from read_dg2.bin)");
            } catch (Exception e) {
                System.out.println("  Warning: Failed to extract image from read_dg2.bin: " + e.getMessage());
            }
        }

        // 2. 生成哈希文件（从 SOD）
        if (sodData != null) {
            try {
                SODInfo sodInfo = SODParser.parse(sodData);
                Map<Integer, byte[]> hashes = sodInfo.getHashes();
                if (hashes != null && !hashes.isEmpty()) {
                    List<String> hashLines = new ArrayList<>();
                    for (Map.Entry<Integer, byte[]> entry : hashes.entrySet()) {
                        String dgName = tagToDgName(entry.getKey());
                        String hashHex = HashUtil.hashToString(entry.getValue());
                        hashLines.add(dgName + " " + hashHex);
                    }
                    Path hashPath = workDir.resolve("read_dg_hashes.txt");
                    Files.write(hashPath, hashLines);
                    System.out.println("  Generated: read_dg_hashes.txt (" + hashLines.size() + " entries)");
                }
            } catch (Exception e) {
                System.out.println("  Warning: Failed to parse SOD: " + e.getMessage());
            }
        }

        // 3. 生成报告
        generateReadReport(workDir);
        System.out.println("  Generated: read_report.txt");
    }

    // ==================== 报告生成（仅 --all） ====================

    private void generateReadReport(Path workDir) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add("============================================================");
        lines.add("Passport Read Report");
        lines.add("============================================================");
        lines.add("Timestamp: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        lines.add("Project:   " + workDir);
        lines.add("");

        // EF.COM
        lines.add("============================================================");
        lines.add("EF.COM");
        lines.add("============================================================");
        Path efcomPath = workDir.resolve("read_ef.com.bin");
        if (Files.exists(efcomPath)) {
            try {
                EFCOMInfo info = EFCOMParser.parse(efcomPath.toString());
                lines.add("LDS Version:    " + info.getLdsVersion());
                lines.add("Unicode Ver:    " + info.getUnicodeVersion());
                List<Integer> tags = info.getPresentTags();
                if (tags != null && !tags.isEmpty()) {
                    StringBuilder tagStr = new StringBuilder();
                    for (int i = 0; i < tags.size(); i++) {
                        if (i > 0) tagStr.append(", ");
                        tagStr.append(String.format("0x%02X", tags.get(i)));
                    }
                    lines.add("Present Tags:  " + tagStr.toString());
                    StringBuilder descStr = new StringBuilder();
                    for (int i = 0; i < tags.size(); i++) {
                        if (i > 0) descStr.append(", ");
                        descStr.append(info.getTagDescription(tags.get(i)));
                    }
                    lines.add("→ " + descStr.toString());
                }
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // DG1
        lines.add("============================================================");
        lines.add("DG1 (MRZ)");
        lines.add("============================================================");
        Path dg1Path = workDir.resolve("read_dg1.bin");
        if (Files.exists(dg1Path)) {
            try {
                ProjectContext ctx = ProjectContext.getInstance();
                lines.add("Document Number: " + ctx.getDocumentNumber());
                lines.add("Birth Date:      " + ctx.getBirthDate());
                lines.add("Expiry Date:     " + ctx.getExpiryDate());
                lines.add("File:            read_dg1.bin");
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
        Path dg2Path = workDir.resolve("read_dg2.bin");
        if (Files.exists(dg2Path)) {
            try {
                DG2Info info = DG2Parser.parse(dg2Path.toString());
                Path jpgPath = workDir.resolve("read_dg2.jpg");
                lines.add("Format:          " + (Files.exists(jpgPath) ? "JPEG" : "Unknown (raw)"));
                lines.add("Dimensions:      " + info.getWidth() + " x " + info.getHeight() + " pixels");
                lines.add("Image Size:      " + info.getImageLength() + " bytes");
                lines.add("File:            " + (Files.exists(jpgPath) ? "read_dg2.jpg" : "read_dg2.bin (image not extracted)"));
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
        Path dg11Path = workDir.resolve("read_dg11.bin");
        if (Files.exists(dg11Path)) {
            try {
                byte[] data = Files.readAllBytes(dg11Path);
                DG11Info info = DG11Parser.parse(data);
                lines.add("Pinyin Name:     " + (info.getPinyinName() != null ? info.getPinyinName() : "(empty)"));
                lines.add("Chinese Name:    " + (info.getChineseName() != null ? info.getChineseName() : "(empty)"));
                lines.add("File:            read_dg11.bin");
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // DG12
        lines.add("============================================================");
        lines.add("DG12 (Additional Document Data)");
        lines.add("============================================================");
        Path dg12Path = workDir.resolve("read_dg12.bin");
        if (Files.exists(dg12Path)) {
            try {
                byte[] data = Files.readAllBytes(dg12Path);
                DG12Info info = DG12Parser.parse(data);
                lines.add("Issuing Authority: " + (info.getIssuingAuthority() != null ? info.getIssuingAuthority() : "(empty)"));
                lines.add("File:            read_dg12.bin");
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
        Path dg15Path = workDir.resolve("read_dg15.bin");
        if (Files.exists(dg15Path)) {
            try {
                DG15Info info = DG15Parser.parse(dg15Path.toString());
                lines.add("Public Key:      RSA " + info.getPublicKey().getModulus().bitLength() + " bits");
                lines.add("File:            read_dg15.bin");
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // SOD
        lines.add("============================================================");
        lines.add("SOD (Security Object Document)");
        lines.add("============================================================");
        Path sodPath = workDir.resolve("read_sod.bin");
        if (Files.exists(sodPath)) {
            try {
                SODInfo info = SODParser.parse(sodPath.toString());
                lines.add("Digest Algorithm:   " + info.getDigestAlgorithm());
                lines.add("Signature Algorithm: " + info.getSignatureAlgorithm());
                if (info.getCertificate() != null) {
                    String subject = info.getCertificate().getSubjectX500Principal().toString();
                    if (subject.length() > 60) subject = subject.substring(0, 57) + "...";
                    lines.add("Certificate:        " + subject);
                    lines.add("Valid From:         " + info.getCertificate().getNotBefore());
                    lines.add("Valid To:           " + info.getCertificate().getNotAfter());
                } else {
                    lines.add("Certificate:        NOT FOUND");
                }
                lines.add("File:               read_sod.bin");
            } catch (Exception e) {
                lines.add("Error: " + e.getMessage());
            }
        } else {
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // Hashes
        lines.add("============================================================");
        lines.add("Data Group Hashes (from SOD)");
        lines.add("============================================================");
        Path hashPath = workDir.resolve("read_dg_hashes.txt");
        if (Files.exists(hashPath)) {
            List<String> hashLines = Files.readAllLines(hashPath);
            if (hashLines.isEmpty()) {
                lines.add("(No hashes)");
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
            lines.add("Status: NOT FOUND");
        }
        lines.add("");

        // Verification
        lines.add("============================================================");
        lines.add("Verification");
        lines.add("============================================================");
        Path localHashPath = workDir.resolve("dg_hashes.txt");
        Path readHashPath = workDir.resolve("read_dg_hashes.txt");
        if (Files.exists(localHashPath) && Files.exists(readHashPath)) {
            Map<DGType, String> local = HashUtil.readHashLines(localHashPath);
            Map<DGType, String> read = HashUtil.readHashLines(readHashPath);
            if (HashUtil.compareHashMap(local, read)) {
                lines.add("✅ All DG hashes match!");
                lines.add("   Write verification PASSED.");
            } else {
                lines.add("❌ Hash mismatch!");
                lines.add("   Write verification FAILED.");
                lines.add("   Compare files manually:");
                lines.add("   fc dg_hashes.txt read_dg_hashes.txt");
            }
        } else {
            if (!Files.exists(localHashPath)) {
                lines.add("⚠️ Local hash file not found: dg_hashes.txt");
                lines.add("   Run 'passport-tool sync' first.");
            }
            if (!Files.exists(readHashPath)) {
                lines.add("⚠️ Card hash file not found: read_dg_hashes.txt");
            }
        }
        lines.add("");

        // Summary
        lines.add("============================================================");
        lines.add("Summary");
        lines.add("============================================================");
        long dgCount = Files.list(workDir)
                .filter(p -> p.getFileName().toString().startsWith("read_dg") && p.getFileName().toString().endsWith(".bin"))
                .count();
        lines.add("Total DGs read:   " + dgCount);
        lines.add("Images:           " + (Files.exists(workDir.resolve("read_dg2.jpg")) ? "1 (read_dg2.jpg)" : "0"));
        lines.add("Status:           " + (dgCount > 0 ? "✅ READ COMPLETE" : "⚠️ NO DATA READ"));
        lines.add("============================================================");

        Path reportPath = workDir.resolve("read_report.txt");
        Files.write(reportPath, lines);
    }

    // ==================== --clear 功能 ====================

    private void runClear() {
        System.out.println("=== Read --clear ===\n");
        System.out.println("Clearing read-generated files...");

        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path workDir = ctx.getWorkDir();

            if (!Files.exists(workDir)) {
                System.out.println("  Project directory not found: " + workDir);
                return;
            }

            String[] generatedFiles = {
                    "read_dg1.bin", "read_dg2.bin", "read_dg2.jpg",
                    "read_dg11.bin", "read_dg12.bin", "read_dg15.bin",
                    "read_sod.bin", "read_ef.com.bin",
                    "read_dg_hashes.txt", "read_report.txt"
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
                System.out.println("  No read-generated files found to delete.");
            } else {
                System.out.println("\n✅ Cleared " + deletedCount + " file(s)");
            }

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== 工具方法 ====================

    private DGType getSelectedDGType() {
        if (dg1) return DGType.DG1;
        if (dg2) return DGType.DG2;
        if (dg11) return DGType.DG11;
        if (dg12) return DGType.DG12;
        if (dg15) return DGType.DG15;
        if (sod) return DGType.SOD;
        if (efcom) return DGType.COM;
        return null;
    }

    private String getReadFileName(DGType dgType) {
        if (dgType == DGType.COM) {
            return "read_ef.com.bin";
        }
        return "read_" + dgType.name().toLowerCase() + ".bin";
    }

    private String tagToDgName(int tag) {
        switch (tag) {
            case 0x60: return "DG1";
            case 0x61: return "DG2";
            case 0x6B: return "DG11";
            case 0x6C: return "DG12";
            case 0x6F: return "DG15";
            case 0x77: return "SOD";
            case 0x01: return "DG1";
            case 0x02: return "DG2";
            case 0x0B: return "DG11";
            case 0x0C: return "DG12";
            case 0x0F: return "DG15";
            default: return "DG" + Integer.toHexString(tag).toUpperCase();
        }
    }
}