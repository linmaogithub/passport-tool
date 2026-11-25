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
package com.passport.lds.parser;

import org.jmrtd.lds.icao.DG1File;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * DG1 parser - extracts MRZ information from DG1 binary.
 */
public class DG1Parser {

    /**
     * Parse DG1 file and return the MRZ string.
     * @param dg1Path path to dg1.bin file
     * @return MRZ string (standard TD3 format, 88 characters, no spaces/newlines)
     * @throws Exception if parsing fails
     */
    public static String parseMrz(Path dg1Path) throws Exception {
        byte[] data = Files.readAllBytes(dg1Path);
        return parseMrz(data);
    }

    /**
     * Parse DG1 data and return the MRZ string.
     * @param dg1Data DG1 binary data
     * @return MRZ string (standard TD3 format, 88 characters, no spaces/newlines)
     * @throws Exception if parsing fails
     */
    public static String parseMrz(byte[] dg1Data) throws Exception {
        try (InputStream in = new ByteArrayInputStream(dg1Data)) {
            DG1File dg1 = new DG1File(in);
            // DG1File.getMRZInfo() 返回包含完整 MRZ 的字符串
            // 格式可能包含换行，需要清理
            String mrz = dg1.getMRZInfo().toString();
            if (mrz == null) {
                throw new Exception("DG1 contains no MRZ data");
            }
            // 移除所有空白字符（换行、空格等），只保留 ASCII 字符
            return mrz.replaceAll("\\s+", "");
        }
    }

    /**
     * Check if a file is a valid DG1 file.
     * @param dg1Path path to dg1.bin file
     * @return true if the file is a valid DG1
     */
    public static boolean isValid(Path dg1Path) {
        try {
            byte[] data = Files.readAllBytes(dg1Path);
            try (InputStream in = new ByteArrayInputStream(data)) {
                new DG1File(in);
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }
}