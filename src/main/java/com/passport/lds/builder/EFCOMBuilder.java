package com.passport.lds.builder;

import com.passport.enhanced.DGType;
import org.jmrtd.lds.icao.COMFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.io.ByteArrayOutputStream;

/**
 * Builder for EF.COM files.
 * Uses JMRTD's COMFile class to generate the binary structure.
 */
public class EFCOMBuilder {

    // Default values (will be adjusted after reading real passport)
    private static final String DEFAULT_LDS_VERSION = "1.7";
    private static final String DEFAULT_UNICODE_VERSION = "4.0.0";


    /**
     * Generate EF.COM binary data with default versions and specified tags.
     * @param presentTags list of tag values (e.g., 0x60, 0x61, 0x6B...)
     * @return binary data for EF.COM
     * @throws IOException if generation fails
     */
    public static byte[] generate(List<Integer> presentTags) throws IOException {
        return generate(presentTags, DEFAULT_LDS_VERSION, DEFAULT_UNICODE_VERSION);
    }

    /**
     * Generate EF.COM binary data with specified versions and tags.
     * @param presentTags list of tag values
     * @param ldsVersion LDS version string (e.g., "1.7")
     * @param unicodeVersion Unicode version string (e.g., "4.0.0")
     * @return binary data for EF.COM
     * @throws IOException if generation fails
     */
    public static byte[] generate(List<Integer> presentTags, String ldsVersion, String unicodeVersion) throws IOException {
        try {
            // 解析版本号
            String[] ldsParts = ldsVersion.split("\\.");
            String ldsMajor = String.format("%02d", Integer.parseInt(ldsParts[0]));
            String ldsMinor = String.format("%02d", Integer.parseInt(ldsParts[1]));

            String[] unicodeParts = unicodeVersion.split("\\.");
            String unicodeMajor = String.format("%02d", Integer.parseInt(unicodeParts[0]));
            String unicodeMinor = String.format("%02d", Integer.parseInt(unicodeParts[1]));
            String unicodeRelease = String.format("%02d", Integer.parseInt(unicodeParts[2]));

            // 先构造内部内容（不含外层 tag）
            ByteArrayOutputStream content = new ByteArrayOutputStream();

            // 5F 01 - LDS Version
            content.write(0x5F);
            content.write(0x01);
            content.write(0x04);
            content.write(ldsMajor.getBytes());
            content.write(ldsMinor.getBytes());

            // 5F 36 - Unicode Version
            content.write(0x5F);
            content.write(0x36);
            content.write(0x06);
            content.write(unicodeMajor.getBytes());
            content.write(unicodeMinor.getBytes());
            content.write(unicodeRelease.getBytes());

            // 5C - Tag List
            content.write(0x5C);
            content.write(presentTags.size());
            for (int tag : presentTags) {
                content.write((byte) tag);
            }

            byte[] contentBytes = content.toByteArray();

            // 添加外层 TLV: tag 0x60, length = contentBytes.length
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(0x60);  // EF.COM 外层 tag

            // 长度编码（支持超过 127 字节）
            if (contentBytes.length < 128) {
                baos.write(contentBytes.length);
            } else {
                baos.write(0x81);
                baos.write(contentBytes.length);
            }

            baos.write(contentBytes);

            return baos.toByteArray();
        } catch (Exception e) {
            throw new IOException("Failed to generate EF.COM: " + e.getMessage(), e);
        }
    }

    /**
     * Scan a directory for DG files and generate the EF.COM tag list.
     *
     * <p>Tag mapping is centralized in {@link com.passport.enhanced.DGType#getLdsTag()}.
     * The result never contains 0x60 (COM itself) — COM is not a data group and
     * must not appear in the EF.COM tag list.</p>
     *
     * @param dirPath directory path (e.g., "./release")
     * @return list of LDS tag values for existing DG files, in file-name order
     */
    public static List<Integer> scanDirectoryForTags(String dirPath) {
        List<Integer> tags = new ArrayList<>();
        Path dir = Paths.get(dirPath);

        String[][] mapping = {
            {"dg1.bin",  "DG1"},
            {"dg2.bin",  "DG2"},
            {"dg5.bin",  "DG5"},
            {"dg11.bin", "DG11"},
            {"dg12.bin", "DG12"},
            {"dg15.bin", "DG15"},
            {"sod.bin",  "SOD"}
        };

        for (String[] map : mapping) {
            Path file = dir.resolve(map[0]);
            if (Files.exists(file)) {
                tags.add(DGType.valueOf(map[1]).getLdsTag());
            }
        }

        return tags;
    }

    /**
     * Standard DG set used when a caller does not have a directory to scan.
     * Does not include COM or DG5.
     */
    public static List<Integer> getDefaultTagList() {
        List<Integer> tags = new ArrayList<>();
        tags.add(DGType.DG1.getLdsTag());
        tags.add(DGType.DG2.getLdsTag());
        tags.add(DGType.DG11.getLdsTag());
        tags.add(DGType.DG12.getLdsTag());
        tags.add(DGType.DG15.getLdsTag());
        tags.add(DGType.SOD.getLdsTag());
        return tags;
    }

    /**
     * Generate EF.COM by scanning a directory and save it to outputFile.
     */
    public static boolean generateFromDirectory(String scanDir, String outputFile) throws IOException {
        List<Integer> tags = scanDirectoryForTags(scanDir);
        if (tags.isEmpty()) {
            throw new IOException("No DG files found in: " + scanDir);
        }
        byte[] comData = generate(tags);

        Path outputPath = Paths.get(outputFile);
        Files.createDirectories(outputPath.getParent());
        Files.write(outputPath, comData);

        return true;
    }

    /**
     * Get default LDS version.
     */
    public static String getDefaultLdsVersion() {
        return DEFAULT_LDS_VERSION;
    }

    /**
     * Get default Unicode version.
     */
    public static String getDefaultUnicodeVersion() {
        return DEFAULT_UNICODE_VERSION;
    }
}
