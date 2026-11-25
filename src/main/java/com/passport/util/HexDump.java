package com.passport.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Simple hex dump tool for binary files.
 * Usage:
 *   java com.passport.util.HexDump <file>           # Normal hex dump
 *   java com.passport.util.HexDump <file> --compact # Compact hex string only
 */
public class HexDump {

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.err.println("Usage: java com.passport.util.HexDump <file> [--compact]");
            System.exit(1);
        }

        String filename = args[0];
        boolean compact = false;

        for (String arg : args) {
            if (arg.equals("--compact") || arg.equals("-c")) {
                compact = true;
            }
        }

        Path path = Paths.get(filename);
        if (!Files.exists(path)) {
            System.err.println("File not found: " + filename);
            System.exit(1);
        }

        byte[] data = Files.readAllBytes(path);

        if (compact) {
            // Output pure hex string without spaces
            StringBuilder sb = new StringBuilder();
            for (byte b : data) {
                sb.append(String.format("%02X", b));
            }
            System.out.println(sb.toString());
        } else {
            printHex(data);
        }
    }

    public static void printHex(byte[] data) {
        int offset = 0;
        int bytesPerLine = 16;
        System.out.printf("File size: %d bytes\n\n", data.length);
        for (int i = 0; i < data.length; i += bytesPerLine) {
            System.out.printf("%08X: ", i);
            for (int j = 0; j < bytesPerLine; j++) {
                if (i + j < data.length) {
                    System.out.printf("%02X ", data[i + j]);
                } else {
                    System.out.print("   ");
                }
            }
            System.out.print(" ");
            for (int j = 0; j < bytesPerLine && i + j < data.length; j++) {
                byte b = data[i + j];
                char c = (b >= 32 && b < 127) ? (char) b : '.';
                System.out.print(c);
            }
            System.out.println();
        }
    }
}