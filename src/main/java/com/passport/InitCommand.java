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
import com.passport.gp.GpExecutor;
import com.passport.lds.mrz.model.MrzComponents;
import com.passport.lds.mrz.parser.ChinaMrzParser;
import com.passport.Project.ProjectContext;
import com.passport.service.CardReset;
import com.passport.service.CardService;
import com.passport.service.CardServiceImpl;
import picocli.CommandLine;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import com.passport.lds.builder.EFCOMBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CommandLine.Command(
        name = "init",
        description = "Write data to the card (PUT DATA + BAC + DGs); the applet must already be installed",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        versionProvider = PassportTool.PassportToolVersionProvider.class
)
public class InitCommand implements Runnable {

    @CommandLine.Option(
            names = {"--mrz"},
            description = "MRZ string (TD1, TD2, or TD3 format)"
    )
    private String mrz;

    @CommandLine.Option(
            names = {"--mrz-file"},
            description = "Read MRZ from file"
    )
    private String mrzFile;

    @CommandLine.Option(
            names = {"--bac"},
            description = "BAC string (docNr,dob,doe)"
    )
    private String bac;

    @CommandLine.Option(
            names = {"--bac-file"},
            description = "Read BAC string from file"
    )
    private String bacFile;

    @CommandLine.Option(
            names = {"--all"},
            description = "Write all DGs from release/ after init"
    )
    private boolean all;

    @CommandLine.Option(
            names = {"--force"},
            description = "Legacy: delete and reinstall the applet before writing"
    )
    private boolean force;

    @CommandLine.Option(
            names = {"--aa", "--with-aa"},
            description = "Install AA private key after init"
    )
    private boolean withAa;

    @CommandLine.Option(
            names = {"--with-com"},
            description = "Write EF.COM with 0x60 (COM) listed in its tag list, like some real documents"
    )
    private boolean withCom;

    @CommandLine.Option(
            names = {"-y", "--yes"},
            description = "Skip confirmation prompt"
    )
    private boolean yes;

    @Override
    public void run() {
        try {
            ProjectContext ctx = ProjectContext.getInstance();
            Path workDir = ctx.getWorkDir();

            // 1. 获取 MRZ/BAC 参数
            String docNr, dob, doe;

            if (mrz != null) {
                String cleaned = mrz.replaceAll("\\s+", "");
                try {
                    ChinaMrzParser parser = new ChinaMrzParser();
                    parser.parse(cleaned);
                    MrzComponents comps = parser.getComponents();
                    docNr = comps.getDocumentNumber();
                    dob = comps.getBirthDate();
                    doe = comps.getExpiryDate();
                    System.out.println("[Init] Parsed from --mrz: " + docNr + "," + dob + "," + doe);
                } catch (Exception e) {
                    System.err.println("Error: Failed to parse MRZ: " + e.getMessage());
                    System.exit(1);
                    return;
                }

            } else if (mrzFile != null && !mrzFile.trim().isEmpty()) {
                Path filePath = Path.of(mrzFile);
                if (!Files.exists(filePath)) {
                    System.err.println("Error: MRZ file not found: " + filePath);
                    System.exit(1);
                    return;
                }
                String content = new String(Files.readAllBytes(filePath)).trim().replaceAll("\\s+", "");
                try {
                    ChinaMrzParser parser = new ChinaMrzParser();
                    parser.parse(content);
                    MrzComponents comps = parser.getComponents();
                    docNr = comps.getDocumentNumber();
                    dob = comps.getBirthDate();
                    doe = comps.getExpiryDate();
                    System.out.println("[Init] Parsed from --mrz-file: " + docNr + "," + dob + "," + doe);
                } catch (Exception e) {
                    System.err.println("Error: Failed to parse MRZ from file: " + e.getMessage());
                    System.exit(1);
                    return;
                }

            } else if (bac != null && !bac.trim().isEmpty()) {
                String[] parts = bac.split(",");
                if (parts.length != 3) {
                    System.err.println("Error: --bac format must be: docNr,dob,doe");
                    System.exit(1);
                    return;
                }
                docNr = parts[0].trim();
                dob = parts[1].trim();
                doe = parts[2].trim();
                System.out.println("[Init] Using --bac: " + docNr + "," + dob + "," + doe);

            } else if (bacFile != null && !bacFile.trim().isEmpty()) {
                Path filePath = Path.of(bacFile);
                if (!Files.exists(filePath)) {
                    System.err.println("Error: BAC file not found: " + filePath);
                    System.exit(1);
                    return;
                }
                String content = new String(Files.readAllBytes(filePath)).trim();
                String[] parts = content.split(",");
                if (parts.length != 3) {
                    System.err.println("Error: BAC file format must be: docNr,dob,doe");
                    System.exit(1);
                    return;
                }
                docNr = parts[0].trim();
                dob = parts[1].trim();
                doe = parts[2].trim();
                System.out.println("[Init] Using --bac-file: " + docNr + "," + dob + "," + doe);

            } else {
                // 尝试从项目文件加载
                ctx.loadBacParams();
                docNr = ctx.getDocumentNumber();
                dob = ctx.getBirthDate();
                doe = ctx.getExpiryDate();
                System.out.println("[Init] Using BAC from project: " + docNr + "," + dob + "," + doe);
            }

            // 2. 显示确认信息
            System.out.println("\n=== Initialize Card ===\n");
            System.out.println("Document Number: " + docNr);
            System.out.println("Birth Date:      " + dob);
            System.out.println("Expiry Date:     " + doe);
            if (all) {
                System.out.println("DG files:        " + workDir + " (--all)");
            }
            if (force) {
                System.out.println("Force:           YES (will reinstall applet)");
            }
            if (withAa) {
                System.out.println("AA:              YES (will install AA private key)");
            }
            System.out.println();

            System.out.println("WARNING: This will DELETE all existing data on the card.");
            if (!yes) {
                System.out.print("Are you sure? (y/N): ");
                BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
                String answer = reader.readLine();
                if (!"y".equalsIgnoreCase(answer)) {
                    System.out.println("Cancelled.");
                    return;
                }
            }

            // 3. 初始化流程
            System.out.println("\nInitializing...");

            // init 只负责“往卡里写数据”，不再自动安装/删除 applet：
            // 安装与删除属于卡管理，交给 `passport-tool applet install|delete`。
            String aid = ctx.getAppletAID();

            if (force) {
                // 遗留用法：--force 仍然是“删掉重装 applet 再初始化”，方便旧脚本。
                System.out.println("[1] --force: deleting and reinstalling applet (legacy)");
                if (GpExecutor.isAppletInstalled(aid)) {
                    if (!GpExecutor.deleteApplet(aid)) {
                        System.err.println("Warning: Failed to delete applet, continuing...");
                    }
                }
                if (!GpExecutor.installApplet(GpExecutor.extractCapFile())) {
                    System.err.println("Error: Failed to install applet");
                    System.exit(1);
                    return;
                }
            } else if (!GpExecutor.isAppletInstalled(aid)) {
                System.err.println("Error: applet " + aid + " is not installed on this card.");
                System.err.println("       Install it first:");
                System.err.println("         passport-tool applet install");
                System.err.println("       (or run init with --force to delete and reinstall it)");
                System.exit(1);
                return;
            } else {
                System.out.println("[2] Applet already installed - initializing data only.");
            }

            // 上一次运行的 BAC 认证态还留在 applet 的 RAM 里时，下一次 GET CHALLENGE 会 6982。
            // 这里先断电复位，让后续 PUT DATA / BAC 从干净状态开始。
            CardReset.reset();

            // 4. PUT DATA（MRZ 初始化）
            System.out.println("[3] Initializing MRZ (PUT DATA)...");
            String putDataApdu = buildPutDataApdu(docNr, dob, doe);
            String selectApdu = "00A40400" + String.format("%02X", aid.length() / 2) + aid + "00";
            System.out.println("  APDU: " + putDataApdu);
            boolean putDataSuccess = GpExecutor.execute(
                    "--apdu", selectApdu,
                    "--apdu", putDataApdu
            );
            if (!putDataSuccess) {
                System.err.println("Error: PUT DATA (MRZ initialization) was rejected by the applet.");
                System.err.println("       BAC cannot work without the MRZ keys.");
                System.err.println("       If the card carries an older applet build, reinstall it:");
                System.err.println("         passport-tool applet delete");
                System.err.println("         passport-tool applet install");
                System.exit(1);
                return;
            }
            System.out.println("  PUT DATA completed.");

            // 5. 设置 BAC 参数并连接卡片
            System.out.println("[4] Connecting to card...");
            CardService cardService = new CardServiceImpl(ctx);
            cardService.setBacParams(docNr, dob, doe);
            cardService.connectAndBAC();
            System.out.println("  BAC successful!");

            // 6. 写入 DGs（如果 --all）
            if (all) {
                System.out.println("[5] Writing all DGs from: " + workDir);
                Map<DGType, byte[]> dataMap = new HashMap<>();
                DGType[] allDGs = {
                        DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12,
                        DGType.DG15, DGType.SOD, DGType.COM
                };

                for (DGType dgType : allDGs) {
                    Path filePath = ctx.getDgPath(dgType);
                    if (!Files.exists(filePath)) {
                        System.out.println("  Skip: " + filePath.getFileName() + " (not found)");
                        continue;
                    }
                    byte[] data = Files.readAllBytes(filePath);
                    dataMap.put(dgType, data);
                    System.out.println("  Loaded: " + filePath.getFileName() + " (" + data.length + " bytes)");
                }

                if (withCom) {
                    List<Integer> tags = EFCOMBuilder.scanDirectoryForTags(workDir.toString());
                    tags.add(0, DGType.COM.getLdsTag());
                    dataMap.put(DGType.COM, EFCOMBuilder.generate(tags));
                    System.out.println("  EF.COM: regenerated with 0x60 (COM) in the tag list");
                }

                if (dataMap.isEmpty()) {
                    System.err.println("Error: No DG files found in " + workDir);
                    System.exit(1);
                    return;
                }

                WriteOptions options = WriteOptions.defaults();
                cardService.writeAllDGs(dataMap, options);
                System.out.println("  All DGs written successfully.");

            } else {
                System.out.println("[5] Skipping DG write (use --all to write all DGs)");
            }

            // 7. 安装 AA（如果 --with-aa）
            if (all && withAa) {
                System.out.println("[6] Installing AA private key...");
                try {
                    java.security.PrivateKey aaPrivateKey = ctx.loadAaPrivateKey();
                    byte[] keyData = aaPrivateKey.getEncoded();
                    cardService.installAaPrivateKey(keyData);
                    System.out.println("  AA private key installed successfully.");
                } catch (UnsupportedOperationException e) {
                    System.out.println("  AA installation not yet implemented in CardService.");
                    System.out.println("  Please use 'aa install' command manually.");
                } catch (Exception e) {
                    System.err.println("  Warning: AA installation failed: " + e.getMessage());
                }
            } else if (withAa && !all) {
                System.out.println("[6] Skipping AA installation (--with-aa requires --all)");
            }

            // 8. 断开连接
            cardService.disconnect();

            System.out.println("\n✅ Init completed successfully!");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ==================== 工具方法 ====================

    /**
     * 构建 PUT DATA APDU
     */
    private String buildPutDataApdu(String docNr, String dob, String doe) {
        while (docNr.length() < 9) docNr += "<";
        while (dob.length() < 6) dob += "<";
        while (doe.length() < 6) doe += "<";

        String mrz21 = docNr + dob + doe;
        if (mrz21.length() != 21) {
            throw new IllegalArgumentException("MRZ must be 21 chars, got " + mrz21.length());
        }

        StringBuilder hex = new StringBuilder();
        for (char c : mrz21.toCharArray()) {
            hex.append(String.format("%02X", (int) c));
        }

        return "00DA0062" + String.format("%02X", 21) + hex.toString() + "00";
    }
}