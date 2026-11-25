package com.passport;

import java.io.*;
import java.nio.file.*;
import org.jmrtd.lds.icao.DG1File;

/**
 * Validate DG binary file format
 */
public class DGFileValidator {

    private static final String DEFAULT_FILE_PATH = "dg1.bin";

    public static void main(String[] args) {
        String filePath = DEFAULT_FILE_PATH;
        if (args.length > 0) {
            filePath = args[0];
        }else {
            // 使用配置的 release 路径
            Path releasePath = com.passport.config.CardConfig.getInstance().getReleasePath();
            filePath = releasePath.resolve("dg1.bin").toString();
        }
        try {
            validate(filePath);
        } catch (Exception e) {
            System.err.println("Validation failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Validate DG1 file
     * @param filePath Path to the DG1 file
     * @throws Exception Thrown when parsing fails
     */
    public static void validate(String filePath) throws Exception {
        System.out.println("=== Validate DG File ===\n");

        // 1. Check if file exists
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new Exception("File not found: " + filePath);
        }

        // 2. Read file
        System.out.println("Reading file: " + filePath);
        byte[] data = Files.readAllBytes(path);
        System.out.println("File size: " + data.length + " bytes");

        // 3. Try to parse as DG1File
        System.out.println("Parsing DG1 structure...");
        DG1File dg1 = new DG1File(new ByteArrayInputStream(data));

        // 4. Output MRZ information
        System.out.println("\nValidation successful! MRZ information:");
        System.out.println(dg1.getMRZInfo().toString());

        System.out.println("\nFile format is correct");
    }
}