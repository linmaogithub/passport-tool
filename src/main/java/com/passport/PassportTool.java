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

import com.passport.lds.LdsCommand;
import com.passport.util.DumpBinCommand;
import com.passport.util.HashCommand;
import com.passport.util.HexBinCommand;
import com.passport.util.KeyGenCommand;
import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;

import java.io.InputStream;
import java.net.URL;
import java.util.Enumeration;
import java.util.jar.Manifest;

@CommandLine.Command(
        name = "passport-tool",
        description = "ePassport Test Card Reader/Writer Tool - FOR TESTING & EDUCATION ONLY",
        versionProvider = PassportTool.PassportToolVersionProvider.class,
        mixinStandardHelpOptions = true,
        header = {
                "passport-tool 0.1.0-alpha",
                "Copyright (c) 2026 Lin Mao",
                "License: MulanPSL-2.0",
                ""
        },
        subcommands = {
                QuickStarterCommand.class,
                SyncCommand.class,
                InitCommand.class,
                com.passport.command.AaCommand.class,
                com.passport.command.AppletCommand.class,
                ReadCommand.class,
                WriteCommand.class,

                ValidateCommand.class,
                LdsCommand.class,
                HexBinCommand.class,
                DumpBinCommand.class,
                HashCommand.class,
                KeyGenCommand.class,
                com.passport.gp.GpCommand.class,
                com.passport.mrz.MrzCommand.class,

        }
)
public class PassportTool implements Runnable {

    private static final String DISCLAIMER =
            "\nDISCLAIMER:\n" +
                    "  This tool is intended SOLELY for testing and educational purposes.\n" +
                    "  It is designed to work ONLY with authorized ePassport test cards\n" +
                    "  in a controlled laboratory or development environment.\n" +
                    "\n" +
                    "  This tool MUST NOT be used to read, copy, clone, or forge any\n" +
                    "  real identity documents, passports, or government-issued credentials.\n" +
                    "\n" +
                    "  The author assumes NO responsibility for any misuse, illegal activities,\n" +
                    "  or violations of applicable laws resulting from the use of this software.\n" +
                    "\n" +
                    "  By using this tool, you agree to comply with all relevant laws and\n" +
                    "  regulations in your jurisdiction.";

    private static final String VERSION;

    static {
        String version = "0.1.0-alpha";
        String buildTime = "unknown";

        try {
            Enumeration<URL> resources = PassportTool.class.getClassLoader()
                    .getResources("META-INF/MANIFEST.MF");
            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                try (InputStream is = url.openStream()) {
                    Manifest manifest = new Manifest(is);
                    String v = manifest.getMainAttributes().getValue("Implementation-Version");
                    String b = manifest.getMainAttributes().getValue("Build-Timestamp");
                    if (v != null) version = v;
                    if (b != null) {
                        buildTime = b.contains("T") ? b.split("T")[0] : b;
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }

        VERSION = version + " (Build: " + buildTime + ")";
    }

    /** 由 picocli 注入，用于在未指定子命令时打印帮助。 */
    @CommandLine.Spec
    private CommandSpec spec;

    @Override
    public void run() {
        // 帮助由 picocli 依据各命令的 @Command 注解生成。
        // 这里曾经是手写文案：0.1.0-alpha 把 applet/aa 拆出去之后，它仍然列着已删除的
        // `cli` 命令，又漏掉 applet/aa/mrz/gp。手写帮助必然与真实命令集脱节，改为自动生成。
        spec.commandLine().usage(System.out);
    }

    public static class PassportToolVersionProvider implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            return new String[]{
                    "passport-tool " + VERSION,
                    "Copyright (c) 2026 Lin Mao",
                    "License: MulanPSL-2.0",
                    DISCLAIMER
            };
        }
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new PassportTool()).execute(args);
        System.exit(exitCode);
    }
}