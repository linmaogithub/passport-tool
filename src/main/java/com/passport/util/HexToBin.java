package com.passport.util;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

/**
 * Convert hexadecimal string to binary file.
 * Usage:
 *   java com.passport.util.HexToBin "61 5B 5F 1F 58" output.bin
 *   java com.passport.util.HexToBin --input hex.txt --output output.bin
 *   echo "61 5B 5F" | java com.passport.util.HexToBin output.bin
 */
public class HexToBin {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            printUsage();
            System.exit(1);
        }

        String inputHex = null;
        String outputFile = null;

        // Parse arguments
        if (args[0].equals("--input") && args.length >= 3) {
            // Read from file
            inputHex = readFromFile(args[1]);
            outputFile = args[3];
        } else if (args[0].equals("--help") || args[0].equals("-h")) {
            printUsage();
            System.exit(0);
        } else if (args.length == 2) {
            // Direct hex string
            inputHex = args[0];
            outputFile = args[1];
        } else if (args.length == 1) {
            // Read from stdin
            outputFile = args[0];
            inputHex = readFromStdin();
        } else {
            printUsage();
            System.exit(1);
        }

        if (inputHex == null || inputHex.trim().isEmpty()) {
            System.err.println("Error: No hex data provided");
            System.exit(1);
        }

        // Convert hex to bytes
        byte[] data = hexToBytes(inputHex);

        // Write to file
        Files.write(Paths.get(outputFile), data);
        System.out.println("Written " + data.length + " bytes to " + outputFile);

        // Optionally show hex dump preview
        if (data.length <= 256) {
            System.out.println();
            HexDump.printHex(data);
        }
    }

    private static String readFromFile(String filename) throws IOException {
        byte[] data = Files.readAllBytes(Paths.get(filename));

        // Detect UTF-16 LE BOM (FF FE)
        if (data.length >= 2 && data[0] == (byte)0xFF && data[1] == (byte)0xFE) {
            // UTF-16 LE, convert to String
            String content = new String(data, StandardCharsets.UTF_16LE);
            return content.trim();
        }

        // Detect UTF-16 BE BOM (FE FF) - less common
        if (data.length >= 2 && data[0] == (byte)0xFE && data[1] == (byte)0xFF) {
            String content = new String(data, StandardCharsets.UTF_16BE);
            return content.trim();
        }

        // Default: treat as UTF-8
        return new String(data, StandardCharsets.UTF_8).trim();
    }

    private static String readFromStdin() throws IOException {
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append(" ");
        }
        return sb.toString().trim();
    }

    private static byte[] hexToBytes(String hex) {
        // Keep only hex characters (0-9, A-F, a-f)
        String cleaned = hex.replaceAll("[^0-9A-Fa-f]", "");

        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("No hex data found");
        }

        if (cleaned.length() % 2 != 0) {
            throw new IllegalArgumentException("Hex string must have even length. Got: " + cleaned.length() + " chars");
        }

        byte[] result = new byte[cleaned.length() / 2];
        for (int i = 0; i < cleaned.length(); i += 2) {
            String byteStr = cleaned.substring(i, i + 2);
            result[i / 2] = (byte) Integer.parseInt(byteStr, 16);
        }
        return result;
    }

    private static void printUsage() {
        System.out.println("HexToBin - Convert hexadecimal string to binary file");
        System.out.println();
        System.out.println("Usage:");
        System.out.println("  java com.passport.util.HexToBin <hex-string> <output-file>");
        System.out.println("  java com.passport.util.HexToBin --input <hex-file> --output <output-file>");
        System.out.println("  echo <hex-string> | java com.passport.util.HexToBin <output-file>");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  java com.passport.util.HexToBin \"61 5B 5F 1F 58\" dg11.bin");
        System.out.println("  java com.passport.util.HexToBin --input hex.txt --output dg11.bin");
        System.out.println();
        System.out.println("The hex string can contain spaces, newlines, '0x' prefixes, and commas.");
    }
}