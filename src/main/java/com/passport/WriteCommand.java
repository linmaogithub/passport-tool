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

import com.passport.enhanced.DGType;
import com.passport.enhanced.WriteOptions;
import com.passport.Project.ProjectContext;
import com.passport.service.CardService;
import com.passport.service.CardServiceImpl;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@CommandLine.Command(
        name = "write",
        description = "Write data to ePassport card",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class WriteCommand implements Runnable {

    @CommandLine.Option(
            names = {"--all"},
            description = "Write all Data Groups from project directory"
    )
    private boolean all;

    @CommandLine.Option(
            names = {"--dg1"},
            description = "Write DG1 (MRZ data)"
    )
    private boolean dg1;

    @CommandLine.Option(
            names = {"--dg2"},
            description = "Write DG2 (face image)"
    )
    private boolean dg2;

    @CommandLine.Option(
            names = {"--dg11"},
            description = "Write DG11 (additional personal data)"
    )
    private boolean dg11;

    @CommandLine.Option(
            names = {"--dg12"},
            description = "Write DG12 (additional document data)"
    )
    private boolean dg12;

    @CommandLine.Option(
            names = {"--dg15"},
            description = "Write DG15 (active authentication public key)"
    )
    private boolean dg15;

    @CommandLine.Option(
            names = {"--sod"},
            description = "Write SOD (security object document)"
    )
    private boolean sod;

    @CommandLine.Option(
            names = {"--efcom"},
            description = "Write EF.COM (common data)"
    )
    private boolean efcom;

    @Override
    public void run() {
        // 统计选中的选项
        long count = (all ? 1 : 0) + (dg1 ? 1 : 0) + (dg2 ? 1 : 0) +
                (dg11 ? 1 : 0) + (dg12 ? 1 : 0) + (dg15 ? 1 : 0) +
                (sod ? 1 : 0) + (efcom ? 1 : 0);

        if (count == 0) {
            System.err.println("Error: Please specify --all or a specific DG to write.");
            System.err.println("Usage: passport-tool write --all");
            System.err.println("       passport-tool write --dg1");
            System.err.println("       passport-tool write --dg2");
            System.err.println("       ...");
            System.exit(1);
            return;
        }

        if (count > 1) {
            System.err.println("Error: Please specify only one of --all or a specific DG.");
            System.exit(1);
            return;
        }

        try {
            ProjectContext ctx = ProjectContext.getInstance();
            CardService cardService = new CardServiceImpl(ctx);

            // 连接卡片并执行 BAC
            System.out.println("=== Write ===\n");
            System.out.println("Connecting to card...");
            cardService.connectAndBAC();

            WriteOptions options = WriteOptions.defaults();

            if (all) {
                writeAll(cardService, ctx, options);
            } else {
                writeSingle(cardService, ctx, options);
            }

            cardService.disconnect();
            System.out.println("\n✅ Write completed successfully.");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== 写入所有 DG ====================

    private void writeAll(CardService cardService, ProjectContext ctx, WriteOptions options) throws Exception {
        System.out.println("\nWriting all Data Groups from: " + ctx.getWorkDir());

        // 要写入的 DG 类型列表（按规范顺序）
        DGType[] dgTypes = {
                DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12,
                DGType.DG15, DGType.SOD, DGType.COM
        };

        Map<DGType, byte[]> dataMap = new HashMap<>();

        for (DGType dgType : dgTypes) {
            Path filePath = ctx.getDgPath(dgType);
            if (!Files.exists(filePath)) {
                System.err.println("  Warning: " + filePath.getFileName() + " not found, skipping");
                continue;
            }

            byte[] data = Files.readAllBytes(filePath);
            dataMap.put(dgType, data);
            System.out.println("  Loaded: " + filePath.getFileName() + " (" + data.length + " bytes)");
        }

        if (dataMap.isEmpty()) {
            System.err.println("Error: No DG files found in " + ctx.getWorkDir());
            System.exit(1);
            return;
        }

        System.out.println("\nWriting " + dataMap.size() + " DGs to card...");
        cardService.writeAllDGs(dataMap, options);
    }

    // ==================== 写入单个 DG ====================

    private void writeSingle(CardService cardService, ProjectContext ctx, WriteOptions options) throws Exception {
        DGType dgType = getSelectedDGType();
        if (dgType == null) {
            System.err.println("Error: Unsupported DG type");
            System.exit(1);
            return;
        }

        Path filePath = ctx.getDgPath(dgType);
        if (!Files.exists(filePath)) {
            System.err.println("Error: " + filePath.getFileName() + " not found in " + ctx.getWorkDir());
            System.err.println("  Run 'passport-tool sync' or 'passport-tool lds gen' first.");
            System.exit(1);
            return;
        }

        byte[] data = Files.readAllBytes(filePath);
        System.out.println("\nWriting " + dgType.getDisplayName() + " from: " + filePath.getFileName());
        System.out.println("  Size: " + data.length + " bytes");

        cardService.writeDG(dgType, data, options);
    }

    // ==================== 工具方法 ====================

    private DGType getSelectedDGType() {
        if (dg1) return DGType.DG1;
        if (dg2) return DGType.DG2;
        if (dg11) return DGType.DG11;
        if (dg12) return DGType.DG12;
        if (dg15) return DGType.DG15;
        if (sod) return DGType.SOD;
        if (efcom) return DGType.COM;
        return null;
    }
}