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

import com.passport.enhanced.DGType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Hash utility for SHA-256 operations.
 * Provides methods to calculate, format, and compare file hashes.
 */
public class HashUtil {

    private static final String ALGORITHM = "SHA-256";

    /**
     * Calculate SHA-256 hash of byte array.
     * @param data input data
     * @return 32-byte hash
     */
    public static byte[] sha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            return digest.digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Calculate SHA-256 hash of a file.
     * @param path file path
     * @return 32-byte hash
     * @throws IOException if file cannot be read
     */
    public static byte[] sha256(Path path) throws IOException {
        byte[] data = Files.readAllBytes(path);
        return sha256(data);
    }

    /**
     * Convert hash bytes to hex string (lowercase).
     * @param hash 32-byte hash
     * @return 64-character hex string
     */
    public static String hashToString(byte[] hash) {
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Calculate SHA-256 hash of a file and return as hex string.
     * @param path file path
     * @return 64-character hex string
     * @throws IOException if file cannot be read
     */
    public static String sha256ToHex(Path path) throws IOException {
        return hashToString(sha256(path));
    }

    /**
     * Generate DG hash lines for all DG files in a directory.
     * Only includes DG types that exist as files.
     *
     * @param dirPath directory containing DG files
     * @return list of hash lines in format "DGx <hash>"
     * @throws IOException if files cannot be read
     */
    public static List<String> generateDgHashLines(Path dirPath) throws IOException {
        List<String> lines = new ArrayList<>();
        DGType[] dgTypes = {DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12, DGType.DG15};

        for (DGType dgType : dgTypes) {
            String fileName = getDgFileName(dgType);
            Path filePath = dirPath.resolve(fileName);
            if (Files.exists(filePath)) {
                String hash = sha256ToHex(filePath);
                lines.add(dgType.name() + " " + hash);
            }
        }
        return lines;
    }

    /**
     * Generate DG hash lines for all DG files in a directory.
     * Includes all DG types regardless of file existence (missing files produce empty hash).
     *
     * @param dirPath directory containing DG files
     * @return map of DGType to hash hex string
     * @throws IOException if files cannot be read
     */
    public static Map<DGType, String> generateDgHashMap(Path dirPath) throws IOException {
        Map<DGType, String> map = new TreeMap<>();
        DGType[] dgTypes = {DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12, DGType.DG15};

        for (DGType dgType : dgTypes) {
            String fileName = getDgFileName(dgType);
            Path filePath = dirPath.resolve(fileName);
            if (Files.exists(filePath)) {
                map.put(dgType, sha256ToHex(filePath));
            }
        }
        return map;
    }

    /**
     * Write hash lines to a file.
     * @param lines hash lines in format "DGx <hash>"
     * @param outputPath output file path
     * @throws IOException if file cannot be written
     */
    public static void writeHashLines(List<String> lines, Path outputPath) throws IOException {
        Files.write(outputPath, lines);
    }

    /**
     * Read hash lines from a file.
     * @param path hash file path
     * @return map of DGType to hash hex string
     * @throws IOException if file cannot be read
     */
    public static Map<DGType, String> readHashLines(Path path) throws IOException {
        Map<DGType, String> map = new TreeMap<>();
        List<String> lines = Files.readAllLines(path);

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split(" ", 2);
            if (parts.length == 2) {
                try {
                    DGType dgType = DGType.valueOf(parts[0]);
                    map.put(dgType, parts[1]);
                } catch (IllegalArgumentException e) {
                    // Skip unknown DG type
                }
            }
        }
        return map;
    }

    /**
     * Compare two hash maps.
     * @param expected expected hashes
     * @param actual actual hashes
     * @return true if all hashes match
     */
    public static boolean compareHashMap(Map<DGType, String> expected, Map<DGType, String> actual) {
        if (expected.size() != actual.size()) {
            return false;
        }
        for (Map.Entry<DGType, String> entry : expected.entrySet()) {
            String actualHash = actual.get(entry.getKey());
            if (actualHash == null || !actualHash.equals(entry.getValue())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Get the expected file name for a DG type.
     */
    private static String getDgFileName(DGType dgType) {
        switch (dgType) {
            case DG1: return "dg1.bin";
            case DG2: return "dg2.bin";
            case DG11: return "dg11.bin";
            case DG12: return "dg12.bin";
            case DG15: return "dg15.bin";
            default: return dgType.name().toLowerCase() + ".bin";
        }
    }
}