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
package com.passport.lds.builder;

import com.passport.lds.model.DG11Info;
import com.passport.lds.util.TLVUtil;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * DG11 builder - builds DG11 binary from DG11Info or dg11.txt.
 * 
 * dg11.txt format:
 *   PinyinName=ZHENG JIAN << YANG BEN
 *   ChineseName=郑健杨本
 * 
 * Fields are optional; missing fields produce empty tags.
 */
public class DG11Builder {

    /**
     * Build DG11 binary from DG11Info.
     * @param info DG11Info containing pinyin and chinese names
     * @return DG11 binary data
     * @throws Exception if building fails
     */
    public static byte[] build(DG11Info info) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        // 1. Chinese Name (UTF-8) - tag 0x5F0E
        byte[] chineseBytes = (info.getChineseName() != null) 
                ? info.getChineseName().getBytes(StandardCharsets.UTF_8) 
                : new byte[0];
        byte[] subDir1 = TLVUtil.encodeTwoByteTag(0x5F0E, chineseBytes);

        // 2. Pinyin Name (ASCII) - tag 0x5F0F
        byte[] pinyinBytes = (info.getPinyinName() != null) 
                ? info.getPinyinName().getBytes(StandardCharsets.US_ASCII) 
                : new byte[0];
        byte[] subDir2 = TLVUtil.encodeTwoByteTag(0x5F0F, pinyinBytes);

        // 3. Directory tag 0x5C listing present child tags
        byte[] dirChildren;
        boolean hasChinese = chineseBytes.length > 0;
        boolean hasPinyin = pinyinBytes.length > 0;

        if (hasChinese && hasPinyin) {
            dirChildren = new byte[4];
            dirChildren[0] = (byte) ((0x5F0E >> 8) & 0xFF);
            dirChildren[1] = (byte) (0x5F0E & 0xFF);
            dirChildren[2] = (byte) ((0x5F0F >> 8) & 0xFF);
            dirChildren[3] = (byte) (0x5F0F & 0xFF);
        } else if (hasChinese) {
            dirChildren = new byte[2];
            dirChildren[0] = (byte) ((0x5F0E >> 8) & 0xFF);
            dirChildren[1] = (byte) (0x5F0E & 0xFF);
        } else if (hasPinyin) {
            dirChildren = new byte[2];
            dirChildren[0] = (byte) ((0x5F0F >> 8) & 0xFF);
            dirChildren[1] = (byte) (0x5F0F & 0xFF);
        } else {
            // Empty DG11 - still valid
            dirChildren = new byte[0];
        }

        byte[] dir = TLVUtil.encodeDir(dirChildren);

        // 4. Assemble inner content: dir + subDir1 + subDir2
        baos.write(dir);
        baos.write(subDir1);
        baos.write(subDir2);
        byte[] innerContent = baos.toByteArray();

        // 5. Wrap with outer tag 0x6B
        baos.reset();
        baos.write(0x6B);
        if (innerContent.length < 128) {
            baos.write(innerContent.length);
        } else {
            baos.write(0x80 | ((innerContent.length >> 8) & 0xFF));
            baos.write(innerContent.length & 0xFF);
        }
        baos.write(innerContent, 0, innerContent.length);

        return baos.toByteArray();
    }

    /**
     * Build DG11 binary from a dg11.txt file.
     * 
     * @param txtPath path to dg11.txt
     * @return DG11 binary data
     * @throws Exception if parsing or building fails
     */
    public static byte[] buildFromTxt(Path txtPath) throws Exception {
        DG11Info info = parseTxt(txtPath);
        return build(info);
    }

    /**
     * Parse dg11.txt into DG11Info.
     * 
     * @param txtPath path to dg11.txt
     * @return DG11Info containing parsed names
     * @throws Exception if parsing fails
     */
    public static DG11Info parseTxt(Path txtPath) throws Exception {
        List<String> lines = Files.readAllLines(txtPath, StandardCharsets.UTF_8);
        String pinyinName = null;
        String chineseName = null;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eqPos = line.indexOf('=');
            if (eqPos <= 0) {
                continue;
            }
            String key = line.substring(0, eqPos).trim();
            String value = line.substring(eqPos + 1).trim();

            if (key.equalsIgnoreCase("PinyinName")) {
                pinyinName = value;
            } else if (key.equalsIgnoreCase("ChineseName")) {
                chineseName = value;
            }
        }

        DG11Info info = new DG11Info();
        if (pinyinName != null) {
            info.setPinyinName(pinyinName);
        }
        if (chineseName != null) {
            info.setChineseName(chineseName);
        }
        return info;
    }

    /**
     * Build DG11 binary and save to file.
     * 
     * @param txtPath path to dg11.txt
     * @param binOutputPath output path for dg11.bin
     * @throws Exception if building or writing fails
     */
    public static void buildFromTxtToFile(Path txtPath, Path binOutputPath) throws Exception {
        byte[] data = buildFromTxt(txtPath);
        Files.write(binOutputPath, data);
    }
}