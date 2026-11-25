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
import com.passport.lds.parser.DG11Parser;
import com.passport.lds.parser.DG12Parser;
import com.passport.lds.parser.DG2Parser;
import com.passport.lds.parser.EFCOMParser;
import com.passport.lds.parser.SODParser;
import com.passport.lds.model.DG11Info;
import com.passport.lds.model.DG12Info;
import com.passport.lds.model.DG2Info;
import com.passport.lds.model.EFCOMInfo;
import com.passport.lds.model.SODInfo;
import com.passport.lds.mrz.parser.ChinaMrzParser;
import com.passport.lds.mrz.model.MrzComponents;
import com.passport.Project.ProjectContext;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.cert.X509Certificate;
import java.util.Map;

@CommandLine.Command(
        name = "parse",
        aliases = {"lds-parse"},
        description = "Parse DG files and display content",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class LdsParseCommand implements Runnable {

    @CommandLine.Option(names = {"--dg11"}, description = "Parse DG11 (default: release/dg11.bin)")
    private boolean dg11;

    @CommandLine.Option(names = {"--dg12"}, description = "Parse DG12 (default: release/dg12.bin)")
    private boolean dg12;

    @CommandLine.Option(names = {"--dg2"}, description = "Parse DG2 (default: release/dg2.bin)")
    private boolean dg2;

    @CommandLine.Option(names = {"--sod"}, description = "Parse SOD (fixed: release/sod.bin)")
    private boolean sod;

    @CommandLine.Option(names = {"--dg15"}, description = "Parse DG15 (default: dg15.bin)")
    private boolean dg15;

    @CommandLine.Option(names = {"--efcom"}, description = "Parse EF.COM (default: release/ef.com.bin)")
    private boolean efcom;

   // @CommandLine.Option(names = {"--mrz"}, description = "Parse MRZ string")
   // private String mrz;

    @CommandLine.Option(names = {"--file"}, description = "Input file path (overrides default, not for --sod)")
    private String file;

    @CommandLine.Option(names = {"--hex"}, description = "Show hex dump (for --dg2: generate dg2.hex file)")
    private boolean hex;

    @Override
    public void run() {
        // 检查互斥
        long count = (dg11 ? 1 : 0) + (dg12 ? 1 : 0) + (dg2 ? 1 : 0) +
                (sod ? 1 : 0) + (efcom ? 1 : 0)  + (dg15 ? 1 : 0); //+ (mrz != null ? 1 : 0)

        if (count == 0) {
            System.err.println("Error: Please specify one of --dg11, --dg12,,--dg15, --dg2, --sod, --efcom, or --mrz");
            System.err.println("Usage: passport-tool lds parse --dg11 [--file <path>] [--hex]");
            System.err.println("       passport-tool lds parse --dg15 [--file <path>]");
          //  System.err.println("       passport-tool lds parse --mrz <MRZ> [--hex]");
            System.exit(1);
            return;
        }

        if (count > 1) {
            System.err.println("Error: Please specify only one of --dg11, --dg12, --dg2, --sod, --efcom, or --mrz");
            System.exit(1);
            return;
        }

        // --mrz 与 --file 互斥
       /* if (mrz != null && file != null) {
            System.err.println("Error: --mrz and --file are mutually exclusive");
            System.exit(1);
            return;
        }*/

        try {
            if (dg11) {
                parseDg11();
            } else if (dg12) {
                parseDg12();
            } else if (dg2) {
                parseDg2();
            } else if (sod) {
                parseSod();
            } else if (efcom) {
                parseEfcom();
            } else if (dg15) {
                parseDg15();
            }
            /* else if (mrz != null) {
                parseMrz();
            }*/
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== DG11 ====================

    private void parseDg11() throws Exception {
        Path inputPath = resolveInputPath("dg11.bin");
        if (!Files.exists(inputPath)) {
            System.err.println("Error: File not found: " + inputPath);
            System.exit(1);
            return;
        }

        byte[] data = Files.readAllBytes(inputPath);
        DG11Info info = DG11Parser.parse(data);

        System.out.println("=== DG11 Parse ===\n");
        System.out.println("File: " + inputPath);
        System.out.println("Size: " + data.length + " bytes\n");
        System.out.println("Pinyin Name:  " + (info.getPinyinName() != null ? info.getPinyinName() : "(empty)"));
        System.out.println("Chinese Name: " + (info.getChineseName() != null ? info.getChineseName() : "(empty)"));

        if (hex) {
            if (info.getPinyinName() != null) {
                byte[] pinyinBytes = info.getPinyinName().getBytes(java.nio.charset.StandardCharsets.US_ASCII);
                System.out.println("  Pinyin Hex: " + bytesToHex(pinyinBytes));
            }
            if (info.getChineseName() != null) {
                byte[] chineseBytes = info.getChineseName().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                System.out.println("  Chinese Hex: " + bytesToHex(chineseBytes));
            }
        }
    }

    // ==================== DG12 ====================

    private void parseDg12() throws Exception {
        Path inputPath = resolveInputPath("dg12.bin");
        if (!Files.exists(inputPath)) {
            System.err.println("Error: File not found: " + inputPath);
            System.exit(1);
            return;
        }

        byte[] data = Files.readAllBytes(inputPath);
        DG12Info info = DG12Parser.parse(data);

        System.out.println("=== DG12 Parse ===\n");
        System.out.println("File: " + inputPath);
        System.out.println("Size: " + data.length + " bytes\n");
        String authority = info.getIssuingAuthority();
        System.out.println("Issuing Authority: " + (authority != null && !authority.isEmpty() ? authority : "(empty)"));

        if (hex && authority != null && !authority.isEmpty()) {
            byte[] authBytes = authority.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            System.out.println("  Hex: " + bytesToHex(authBytes));
        }
    }

    // ==================== DG2 ====================

    private void parseDg2() throws Exception {
        Path inputPath = resolveInputPath("dg2.bin");
        if (!Files.exists(inputPath)) {
            System.err.println("Error: File not found: " + inputPath);
            System.exit(1);
            return;
        }

        DG2Info info = DG2Parser.parse(inputPath.toString());

        System.out.println("=== DG2 Parse ===\n");
        System.out.println("File: " + inputPath);
        System.out.println("Size: " + Files.size(inputPath) + " bytes");
        System.out.println("Image Format: " + detectImageFormat(info));
        System.out.println("Width:  " + info.getWidth() + " pixels");
        System.out.println("Height: " + info.getHeight() + " pixels");
        System.out.println("Image Data Size: " + info.getImageLength() + " bytes");

        if (hex) {
            // 生成 dg2.hex 文件
            Path hexPath = inputPath.getParent().resolve("dg2.hex");
            byte[] data = Files.readAllBytes(inputPath);
            StringBuilder sb = new StringBuilder();
            for (byte b : data) {
                sb.append(String.format("%02X", b));
            }
            Files.write(hexPath, sb.toString().getBytes());
            System.out.println("\n✅ Created: " + hexPath + " (" + sb.length() + " bytes)");
        }
    }

    // ==================== DG15 ====================
    private void parseDg15() throws Exception {
        Path inputPath = resolveInputPath("dg15.bin");
        if (!Files.exists(inputPath)) {
            System.err.println("Error: File not found: " + inputPath);
            System.err.println("  Run 'passport-tool lds gen --dg15' first.");
            System.exit(1);
            return;
        }

        byte[] data = Files.readAllBytes(inputPath);

        System.out.println("=== DG15 Parse ===\n");
        System.out.println("File: " + inputPath);
        System.out.println("Size: " + data.length + " bytes\n");

        // DG15 格式: 0x6F (Tag) + 长度 + SubjectPublicKeyInfo
        // 需要去掉外层 TLV，提取内部的 SubjectPublicKeyInfo
        try {
            byte[] spkiData = extractSubjectPublicKeyInfo(data);

            java.security.spec.X509EncodedKeySpec keySpec = new java.security.spec.X509EncodedKeySpec(spkiData);
            java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA");
            java.security.PublicKey publicKey = kf.generatePublic(keySpec);

            System.out.println("Algorithm: " + publicKey.getAlgorithm());
            System.out.println("Format:    " + publicKey.getFormat());

            if (publicKey instanceof java.security.interfaces.RSAPublicKey) {
                java.security.interfaces.RSAPublicKey rsaKey = (java.security.interfaces.RSAPublicKey) publicKey;
                System.out.println("Key Size:  " + rsaKey.getModulus().bitLength() + " bits");
            }

            // 计算 SHA-256 指纹（对整个 DG15 数据）
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            System.out.println("SHA-256:   " + bytesToHex(digest));

        } catch (Exception e) {
            System.out.println("⚠️  Unable to parse DG15: " + e.getMessage());
            System.out.println("   Showing raw hex dump:");
            System.out.println(bytesToHex(data));
        }
    }

    /**
     * 从 DG15 TLV 中提取 SubjectPublicKeyInfo
     * DG15 格式: 0x6F + 长度 + SubjectPublicKeyInfo (SEQUENCE)
     */
    private byte[] extractSubjectPublicKeyInfo(byte[] dg15Data) throws Exception {
        // 检查第一个字节是否为 0x6F (DG15 Tag)
        if (dg15Data.length < 3 || dg15Data[0] != 0x6F) {
            // 如果不是 DG15 TLV，尝试直接解析为 SubjectPublicKeyInfo
            return dg15Data;
        }

        int pos = 1;
        int length = 0;

        // 解析长度（BER-TLV）
        if ((dg15Data[pos] & 0x80) == 0) {
            // 短格式：长度 < 128
            length = dg15Data[pos] & 0x7F;
            pos += 1;
        } else {
            // 长格式
            int lenBytes = dg15Data[pos] & 0x7F;
            pos += 1;
            for (int i = 0; i < lenBytes; i++) {
                length = (length << 8) | (dg15Data[pos + i] & 0xFF);
            }
            pos += lenBytes;
        }

        // 检查长度是否匹配
        if (pos + length != dg15Data.length) {
            throw new Exception("Invalid DG15 length: expected " + length + ", actual " + (dg15Data.length - pos));
        }

        // 提取内部数据（应该是 SubjectPublicKeyInfo，以 0x30 开头）
        byte[] innerData = new byte[length];
        System.arraycopy(dg15Data, pos, innerData, 0, length);

        // 检查是否为 SEQUENCE
        if (innerData.length < 2 || innerData[0] != 0x30) {
            throw new Exception("Invalid SubjectPublicKeyInfo: expected SEQUENCE (0x30)");
        }

        return innerData;
    }

    private String detectImageFormat(DG2Info info) {
        // 通过文件头检测
        try {
            byte[] data = info.getImageData();
            if (data.length >= 4) {
                if (data[0] == (byte)0xFF && data[1] == (byte)0xD8) {
                    return "JPEG (detected)";
                }
                if (data[0] == 0x00 && data[1] == 0x00 && data[2] == 0x00 && data[3] == 0x0C) {
                    return "JPEG2000 / JP2 (detected)";
                }
            }
        } catch (Exception ignored) {
        }
        return "Unknown (raw)";
    }

    // ==================== SOD ====================

    private void parseSod() throws Exception {
        ProjectContext ctx = ProjectContext.getInstance();
        Path inputPath = ctx.getDgPath(DGType.SOD);  // release/sod.bin，固定

        if (!Files.exists(inputPath)) {
            System.err.println("Error: File not found: " + inputPath);
            System.err.println("SOD is fixed to project directory. Run 'lds gen --sod' first.");
            System.exit(1);
            return;
        }

        SODInfo info = SODParser.parse(inputPath.toString());

        System.out.println("=== SOD Parse ===\n");
        System.out.println("File: " + inputPath);
        System.out.println("Size: " + Files.size(inputPath) + " bytes\n");
        System.out.println("Digest Algorithm:   " + info.getDigestAlgorithm());
        System.out.println("Signature Algorithm: " + info.getSignatureAlgorithm());

        X509Certificate cert = info.getCertificate();
        if (cert != null) {
            System.out.println("\nCertificate:");
            System.out.println("  Subject:      " + cert.getSubjectX500Principal());
            System.out.println("  Issuer:       " + cert.getIssuerX500Principal());
            System.out.println("  Valid From:   " + cert.getNotBefore());
            System.out.println("  Valid To:     " + cert.getNotAfter());
            System.out.println("  Serial:       " + cert.getSerialNumber());
        } else {
            System.out.println("\nCertificate: NOT FOUND");
        }

        Map<Integer, byte[]> hashes = info.getHashes();
        if (hashes != null && !hashes.isEmpty()) {
            System.out.println("\nData Group Hashes (" + hashes.size() + " entries):");
            for (Map.Entry<Integer, byte[]> entry : hashes.entrySet()) {
                String dgName = tagToDgName(entry.getKey());
                byte[] hash = entry.getValue();
                if (hex) {
                    System.out.println("  " + dgName + ": " + bytesToHex(hash) + " (" + hash.length + " bytes)");
                } else {
                    System.out.println("  " + dgName + ": " + hash.length + " bytes");
                }
            }
        } else {
            System.out.println("\nData Group Hashes: NONE");
        }
    }

    // ==================== EF.COM ====================

    private void parseEfcom() throws Exception {
        Path inputPath = resolveInputPath("ef.com.bin");
        if (!Files.exists(inputPath)) {
            System.err.println("Error: File not found: " + inputPath);
            System.exit(1);
            return;
        }

        EFCOMInfo info = EFCOMParser.parse(inputPath.toString());

        System.out.println("=== EF.COM Parse ===\n");
        System.out.println("File: " + inputPath);
        System.out.println("Size: " + Files.size(inputPath) + " bytes\n");
        System.out.println("LDS Version:    " + info.getLdsVersion());
        System.out.println("Unicode Version: " + info.getUnicodeVersion());

        var tags = info.getPresentTags();
        if (tags != null && !tags.isEmpty()) {
            System.out.println("\nPresent Tags:");
            for (int tag : tags) {
                String desc = info.getTagDescription(tag);
                String file = getTagFileName(tag);
                System.out.println("  0x" + String.format("%02X", tag) + "  " + desc + "  [" + file + "]");
            }
        }

        if (hex) {
            byte[] data = Files.readAllBytes(inputPath);
            System.out.println("\nHex dump:");
            for (int i = 0; i < data.length; i++) {
                System.out.printf("%02X ", data[i]);
                if ((i + 1) % 16 == 0) System.out.println();
            }
            System.out.println();
        }
    }

    // ==================== MRZ ====================

   /* private void parseMrz() throws Exception {
        String rawMrz = mrz;

        // 如果指定了 --file，从文件读取
        if (file != null && !file.trim().isEmpty()) {
            Path filePath = Path.of(file);
            if (!Files.exists(filePath)) {
                System.err.println("Error: File not found: " + filePath);
                System.exit(1);
                return;
            }
            rawMrz = new String(Files.readAllBytes(filePath)).trim();
        }

        if (rawMrz == null || rawMrz.isEmpty()) {
            System.err.println("Error: MRZ is empty");
            System.exit(1);
            return;
        }

        rawMrz = rawMrz.replaceAll("\\s+", "");

        System.out.println("=== Parse MRZ ===\n");
        System.out.println("Raw MRZ (" + rawMrz.length() + " chars):");
        System.out.println(rawMrz + "\n");

        ChinaMrzParser parser = new ChinaMrzParser();
        parser.parse(rawMrz);
        MrzComponents comps = parser.getComponents();

        System.out.println("Document Number: " + comps.getDocumentNumber());
        System.out.println("Birth Date:      " + comps.getBirthDate());
        System.out.println("Expiry Date:     " + comps.getExpiryDate());
        System.out.println("Document Type:   " + comps.getDocType());

        if (hex) {
            byte[] bytes = rawMrz.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            System.out.println("\nHex dump:");
            for (int i = 0; i < bytes.length; i++) {
                System.out.printf("%02X ", bytes[i]);
                if ((i + 1) % 16 == 0) System.out.println();
            }
            System.out.println();
        }
    }*/

    // ==================== 工具方法 ====================

    private Path resolveInputPath(String defaultFileName) {
        ProjectContext ctx = ProjectContext.getInstance();
        if (file != null && !file.trim().isEmpty()) {
            return Path.of(file);
        }
        return ctx.getWorkDir().resolve(defaultFileName);
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    private String tagToDgName(int tag) {
        DGType type = DGType.fromLdsTag(tag);
        return type == null ? "0x" + String.format("%02X", tag) : type.name();
    }

    private String getTagFileName(int tag) {
        DGType type = DGType.fromLdsTag(tag);
        if (type == null) {
            return "unknown";
        }
        switch (type) {
            case COM:  return "ef.com.bin";
            case DG1:  return "dg1.bin";
            case DG2:  return "dg2.bin";
            case DG5:  return "dg5.bin";
            case DG11: return "dg11.bin";
            case DG12: return "dg12.bin";
            case DG15: return "dg15.bin";
            case SOD:  return "sod.bin";
            default:   return "unknown";
        }
    }
}