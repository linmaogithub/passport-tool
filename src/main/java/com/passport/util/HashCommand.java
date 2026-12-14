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
        name = "hash",
        description = "Calculate SHA-256 hash of a file",
        mixinStandardHelpOptions = true
)
public class HashCommand implements Runnable {

    @CommandLine.Parameters(index = "0", description = "File to hash")
    private String file;

    @Override
    public void run() {
        try {
            byte[] data = Files.readAllBytes(Paths.get(file));
            byte[] hash = HashUtil.sha256(data);
            String hashHex = HashUtil.hashToString(hash);
            System.out.println(hashHex + "  " + file);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}