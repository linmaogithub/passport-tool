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
package com.passport.gp;

import com.passport.PassportTool;
import picocli.CommandLine;

@CommandLine.Command(
        name = "gp",
        description = "Execute GlobalPlatformPro commands (pass-through to gp.jar)",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class GpCommand implements Runnable {

    /**
     * 使用 Unmatched 收集所有未识别的参数，包括 --list、--apdu 等
     */
    @CommandLine.Unmatched
    private String[] args;

    /**
     * 使用 Parameters 作为备选（当 Unmatched 捕获不到时）
     */
    @CommandLine.Parameters(
            paramLabel = "<args>",
            description = "Arguments to pass to gp.jar",
            arity = "0..*",
            defaultValue = ""
    )
    private String[] paramArgs;

    @Override
    public void run() {
        try {
            // 优先使用 Unmatched 捕获的参数，如果没有则使用 Parameters
            String[] finalArgs = null;
            if (args != null && args.length > 0) {
                finalArgs = args;
            } else if (paramArgs != null && paramArgs.length > 0 && !paramArgs[0].isEmpty()) {
                finalArgs = paramArgs;
            }

            // 如果没有参数，显示帮助
            if (finalArgs == null || finalArgs.length == 0) {
                printUsage();
                return;
            }

            // 直接传递给 GpExecutor
            boolean success = GpExecutor.execute(finalArgs);
            if (!success) {
                System.exit(1);
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    private void printUsage() {
        System.out.println("Usage: passport-tool gp <gp-arguments...>");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  passport-tool gp --apdu 00A4040007A000000247100100");
        System.out.println("  passport-tool gp --list");
        System.out.println("  passport-tool gp --delete A0000002471001");
        System.out.println("  passport-tool gp --install /path/to/applet.cap");
        System.out.println();
        System.out.println("All arguments are passed directly to gp.jar.");
        System.out.println("Keys and reader are automatically configured from project.");
        System.out.println();
        System.out.println("Note: If arguments start with --, use '--' separator:");
        System.out.println("  passport-tool gp -- --list");
    }
}