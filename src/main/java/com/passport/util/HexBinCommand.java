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

import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Paths;

@CommandLine.Command(
        name = "hexbin",
        description = "Convert hex string to binary file",
        mixinStandardHelpOptions = true
)
public class HexBinCommand implements Runnable {

    @CommandLine.Parameters(index = "0", description = "Hex string")
    private String hexInput;

    @CommandLine.Parameters(index = "1", description = "Output binary file")
    private String outputFile;

    @CommandLine.Option(names = {"--input"}, description = "Read hex from file instead of command line")
    private String inputFile;

    @Override
    public void run() {
        try {
            String hex;
            if (inputFile != null && !inputFile.isEmpty()) {
                hex = new String(Files.readAllBytes(Paths.get(inputFile))).trim();
            } else if (hexInput != null && !hexInput.isEmpty()) {
                hex = hexInput;
            } else {
                System.err.println("Error: No hex input provided.");
                System.err.println("Usage: hexbin <hex-string> <output-file>");
                System.err.println("       hexbin --input <hex-file> <output-file>");
                System.exit(1);
                return;
            }

            hex = hex.replaceAll("\\s+", "").replaceAll("0x", "").replaceAll(",", "");
            byte[] data = hexStringToBytes(hex);
            Files.write(Paths.get(outputFile), data);
            System.out.println("Written " + data.length + " bytes to " + outputFile);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static byte[] hexStringToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }
}