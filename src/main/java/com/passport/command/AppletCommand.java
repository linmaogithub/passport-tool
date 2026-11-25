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
package com.passport.command;

import com.passport.Project.ProjectContext;
import com.passport.gp.GpExecutor;
import picocli.CommandLine;

import java.nio.file.Path;

/**
 * 卡管理命令：安装 / 删除 / 查询 applet。
 *
 * <p>与 {@code init} 分开：{@code init} 只负责往卡里写数据，applet 的安装和删除
 * 属于卡管理，从这里执行。重复 {@code init} 不需要重新安装 applet。</p>
 */
@CommandLine.Command(
        name = "applet",
        description = "Manage the ePassport applet on the card (install / delete / status)",
        mixinStandardHelpOptions = true,
        subcommands = {
                AppletCommand.Status.class,
                AppletCommand.Install.class,
                AppletCommand.Delete.class
        }
)
public class AppletCommand implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    private static String aid() {
        return ProjectContext.getInstance().getAppletAID();
    }

    /** 查询卡上是否已安装本项目 applet。 */
    @CommandLine.Command(
            name = "status",
            description = "Show whether the applet is installed on the card",
            mixinStandardHelpOptions = true
    )
    public static class Status implements Runnable {
        @Override
        public void run() {
            try {
                String aid = aid();
                boolean installed = GpExecutor.isAppletInstalled(aid);
                System.out.println("Applet AID: " + aid);
                System.out.println("Installed : " + (installed ? "YES" : "NO"));
                if (!installed) {
                    System.out.println("Install it with: passport-tool applet install");
                }
                System.exit(installed ? 0 : 1);
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(2);
            }
        }
    }

    /** 安装 applet（CAP 从 jar 资源解出）。 */
    @CommandLine.Command(
            name = "install",
            description = "Install the applet CAP on the card",
            mixinStandardHelpOptions = true
    )
    public static class Install implements Runnable {
        @Override
        public void run() {
            try {
                String aid = aid();
                if (GpExecutor.isAppletInstalled(aid)) {
                    System.out.println("Applet " + aid + " is already installed. Nothing to do.");
                    System.out.println("Use 'applet delete' first if you really want to reinstall it.");
                    return;
                }
                Path cap = GpExecutor.extractCapFile();
                System.out.println("[Applet] Installing " + aid + " from " + cap.getFileName());
                if (!GpExecutor.installApplet(cap)) {
                    System.err.println("Error: applet installation failed.");
                    System.exit(1);
                    return;
                }
                System.out.println("Applet installed. Next: passport-tool init --all --mrz \"<MRZ>\"");
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(2);
            }
        }
    }

    /** 删除 applet（会清空 applet 内的全部数据）。 */
    @CommandLine.Command(
            name = "delete",
            description = "Delete the applet from the card (all card data is lost)",
            mixinStandardHelpOptions = true
    )
    public static class Delete implements Runnable {

        @CommandLine.Option(names = {"-y", "--yes"}, description = "Skip confirmation prompt")
        private boolean yes;

        @Override
        public void run() {
            try {
                String aid = aid();
                if (!GpExecutor.isAppletInstalled(aid)) {
                    System.out.println("Applet " + aid + " is not installed. Nothing to delete.");
                    return;
                }
                if (!yes) {
                    System.out.print("Delete applet " + aid + " and all its data? (y/N): ");
                    String answer = new java.io.BufferedReader(
                            new java.io.InputStreamReader(System.in)).readLine();
                    if (!"y".equalsIgnoreCase(answer)) {
                        System.out.println("Cancelled.");
                        return;
                    }
                }
                System.out.println("[Applet] Deleting " + aid + " ...");
                if (!GpExecutor.deleteApplet(aid)) {
                    System.err.println("Error: applet deletion failed.");
                    System.exit(1);
                    return;
                }
                System.out.println("Applet deleted. The card is blank again.");
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(2);
            }
        }
    }
}
