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

import picocli.CommandLine;

@CommandLine.Command(
        name = "validate",
        description = "Validate ePassport card data (placeholder)",
        mixinStandardHelpOptions = false,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class ValidateCommand implements Runnable {

    @CommandLine.Option(
            names = {"-h", "--help"}
    )
    private boolean help;

    @Override
    public void run() {
        if (help) {
            printHelp();
        } else {
            printPlaceholder();
        }
    }

    private void printPlaceholder() {
        System.out.println("=== validate ===\n");
        System.out.println("⚠️  This command is under design.");
        System.out.println();
        System.out.println("The validate command will eventually provide:");
        System.out.println("  - Compare card data with local DG files");
        System.out.println("  - Verify SOD signature");
        System.out.println("  - Check DG hash consistency");
        System.out.println("  - Validate MRZ vs DG1 consistency");
        System.out.println();
        System.out.println("For now, please use existing commands to manually verify:");
        System.out.println("  - passport-tool read --all      (read card data)");
        System.out.println("  - passport-tool sync            (generate local hashes)");
        System.out.println("  - fc dg_hashes.txt read_dg_hashes.txt  (compare hashes)");
        System.out.println();
        System.out.println("Design input is welcome.");
    }

    private void printHelp() {
        // 与 printPlaceholder() 完全相同
        printPlaceholder();
    }
}