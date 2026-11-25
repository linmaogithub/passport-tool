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

import com.passport.Project.ProjectContext;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * GP JAR executor.
 * Extracts gp.jar from resources and executes GP commands.
 */
public class GpExecutor {

    private static Path gpJarPath;
    private static final String GP_JAR_RESOURCE = "/tools/gp.jar";

    // 不内置具体读卡器型号；为空时由 GlobalPlatformPro 自行探测。
    private static final String DEFAULT_READER = "";

    /**
     * Ensure gp.jar is extracted to temp directory.
     */
    private static synchronized Path getGpJar() throws IOException {
        if (gpJarPath != null && Files.exists(gpJarPath)) {
            return gpJarPath;
        }

        try (InputStream is = GpExecutor.class.getResourceAsStream(GP_JAR_RESOURCE)) {
            if (is == null) {
                throw new FileNotFoundException("GP JAR not found in resources: " + GP_JAR_RESOURCE);
            }

            Path tempFile = Files.createTempFile("gp-", ".jar");
            Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
            tempFile.toFile().deleteOnExit();

            gpJarPath = tempFile;
            return gpJarPath;
        }
    }

    /**
     * Get ProjectContext instance.
     */
    private static ProjectContext getContext() {
        try {
            return ProjectContext.getInstance();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get reader name from ProjectContext or default.
     */
    private static String getReaderName() {
        ProjectContext ctx = getContext();
        if (ctx != null) {
            try {
                String name = ctx.getReaderName();
                if (name != null && !name.trim().isEmpty()) {
                    return name;
                }
            } catch (Exception e) {
                // fall through
            }
        }
        return DEFAULT_READER;
    }

    /**
     * Get key from ProjectContext. Returns empty string when not configured.
     */
    private static String getKeyEnc() {
        ProjectContext ctx = getContext();
        if (ctx != null) {
            try {
                String key = ctx.getKeyEnc();
                if (key != null && !key.trim().isEmpty()) {
                    return key.trim();
                }
            } catch (Exception e) {
                // fall through
            }
        }
        return "";
    }

    private static String getKeyMac() {
        ProjectContext ctx = getContext();
        if (ctx != null) {
            try {
                String key = ctx.getKeyMac();
                if (key != null && !key.trim().isEmpty()) {
                    return key.trim();
                }
            } catch (Exception e) {
                // fall through
            }
        }
        return "";
    }

    private static String getKeyDek() {
        ProjectContext ctx = getContext();
        if (ctx != null) {
            try {
                String key = ctx.getKeyDek();
                if (key != null && !key.trim().isEmpty()) {
                    return key.trim();
                }
            } catch (Exception e) {
                // fall through
            }
        }
        return "";
    }

    /**
     * GP keys must be configured explicitly; there are no built-in defaults.
     */
    private static void requireKeys() {
        if (getKeyEnc().isEmpty() || getKeyMac().isEmpty() || getKeyDek().isEmpty()) {
            throw new IllegalStateException(
                    "GP keys are not configured. Set cardKeys.keyEnc/keyMac/keyDek in passport-tool.json " +
                    "before installing or deleting applets. There are no built-in default keys.");
        }
    }

    /**
     * Render a command for logging without leaking key material.
     */
    private static String redactCommand(List<String> cmd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cmd.size(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            String arg = cmd.get(i);
            String previous = i > 0 ? cmd.get(i - 1) : "";
            if (previous.equals("--key-enc") || previous.equals("--key-mac") || previous.equals("--key-dek")) {
                sb.append("***");
            } else {
                sb.append(arg);
            }
        }
        return sb.toString();
    }

    /**
     * Execute GP command with given arguments.
     */
    public static boolean execute(String... args) throws Exception {
        Path gpJar = getGpJar();
        requireKeys();

        List<String> cmd = new ArrayList<>();
        cmd.add("java");
        cmd.add("-jar");
        cmd.add(gpJar.toString());

        // Add GP keys from ProjectContext
        cmd.add("--key-enc");
        cmd.add(getKeyEnc());
        cmd.add("--key-mac");
        cmd.add(getKeyMac());
        cmd.add("--key-dek");
        cmd.add(getKeyDek());

        // Add reader from ProjectContext (only when configured; otherwise let GP auto-detect)
        String readerName = getReaderName();
        if (!readerName.isEmpty()) {
            cmd.add("--reader");
            cmd.add(readerName);
        }

        // Force CLR mode for test card compatibility
        cmd.add("--mode");
        cmd.add("CLR");

        // Add user args
        for (String arg : args) {
            cmd.add(arg);
        }

        // Debug: print command with key material redacted
        System.out.println("[GP] Executing: " + redactCommand(cmd));

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);

        Process process = pb.start();

        // Read output
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
        }

        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            System.err.println("[GP] Command timed out");
            return false;
        }

        return process.exitValue() == 0;
    }

    /**
     * Execute GP command and capture output as string.
     */
    public static String executeAndCapture(String... args) throws Exception {
        Path gpJar = getGpJar();
        requireKeys();

        List<String> cmd = new ArrayList<>();
        cmd.add("java");
        cmd.add("-jar");
        cmd.add(gpJar.toString());

        cmd.add("--key-enc");
        cmd.add(getKeyEnc());
        cmd.add("--key-mac");
        cmd.add(getKeyMac());
        cmd.add("--key-dek");
        cmd.add(getKeyDek());

        String readerName = getReaderName();
        if (!readerName.isEmpty()) {
            cmd.add("--reader");
            cmd.add(readerName);
        }

        cmd.add("--mode");
        cmd.add("CLR");

        for (String arg : args) {
            cmd.add(arg);
        }

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);

        Process process = pb.start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        process.waitFor(30, TimeUnit.SECONDS);
        return output.toString();
    }

    /**
     * Check if applet is installed.
     */
    public static boolean isAppletInstalled(String aid) throws Exception {
        String output = executeAndCapture("--list");
        return output.contains(aid);
    }

    /**
     * Delete applet.
     */
    public static boolean deleteApplet(String aid) throws Exception {
        System.out.println("[GP] Deleting applet: " + aid);
        return execute("--delete", aid, "--force");
    }

    /**
     * Install CAP file.
     */
    public static boolean installApplet(Path capPath) throws Exception {
        System.out.println("[GP] Installing applet from: " + capPath);
        return execute("--install", capPath.toString());
    }

    /**
     * Extract CAP file from resources.
     */
    public static Path extractCapFile() throws IOException {
        String capResource = "/applet/passportapplet.cap";
        try (InputStream is = GpExecutor.class.getResourceAsStream(capResource)) {
            if (is == null) {
                throw new FileNotFoundException("CAP file not found: " + capResource);
            }

            Path tempFile = Files.createTempFile("passportapplet-", ".cap");
            Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
            tempFile.toFile().deleteOnExit();

            return tempFile;
        }
    }
}