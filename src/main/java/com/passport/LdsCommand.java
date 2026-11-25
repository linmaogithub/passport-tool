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
package com.passport.lds;

import com.passport.PassportTool;
import picocli.CommandLine;

@CommandLine.Command(
        name = "lds",
        description = "LDS (Logical Data Structure) operations for ePassport",
        mixinStandardHelpOptions = true,
        versionProvider = PassportTool.PassportToolVersionProvider.class,
        subcommands = {
                LdsParseCommand.class,
                LdsGenCommand.class,
                LdsExtractCommand.class,
                LdsExportCommand.class
        }
)
public class LdsCommand implements Runnable {

    @Override
    public void run() {
        // 无参数时显示帮助
        CommandLine.usage(this, System.out);
    }
}