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
        name = "dumpbin",
        description = "Dump binary file as hex",
        mixinStandardHelpOptions = true
)
public class DumpBinCommand implements Runnable {

    @CommandLine.Parameters(index = "0", description = "File to dump")
    private String file;

    @CommandLine.Option(names = {"--compact", "-c"}, description = "Compact hex string only (no spaces, no addresses)")
    private boolean compact;

    @Override
    public void run() {
        try {
            byte[] data = Files.readAllBytes(Paths.get(file));
            if (compact) {
                for (byte b : data) {
                    System.out.printf("%02X", b);
                }
                System.out.println();
            } else {
                printHex(data);
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void printHex(byte[] data) {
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