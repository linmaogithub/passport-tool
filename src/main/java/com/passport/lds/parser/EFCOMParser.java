package com.passport.lds.parser;

import com.passport.lds.model.EFCOMInfo;
import org.jmrtd.lds.icao.COMFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser for EF.COM files.
 * Uses JMRTD's COMFile class to parse the binary structure.
 */
public class EFCOMParser {

    /**
     * Parse EF.COM from a file path.
     * @param filePath path to ef.com.bin file
     * @return EFCOMInfo containing parsed data
     * @throws IOException if file reading or parsing fails
     */
    public static EFCOMInfo parse(String filePath) throws IOException {
        return parse(Paths.get(filePath));
    }

    /**
     * Parse EF.COM from a Path.
     * @param path path to ef.com.bin file
     * @return EFCOMInfo containing parsed data
     * @throws IOException if file reading or parsing fails
     */
    public static EFCOMInfo parse(Path path) throws IOException {
        byte[] data = Files.readAllBytes(path);
        return parse(data);
    }

    /**
     * Parse EF.COM from binary data.
     * @param data raw EF.COM binary data
     * @return EFCOMInfo containing parsed data
     * @throws IOException if parsing fails
     */
    public static EFCOMInfo parse(byte[] data) throws IOException {
        try (InputStream in = new ByteArrayInputStream(data)) {
            COMFile comFile = new COMFile(in);
            
            String ldsVersion = comFile.getLDSVersion();
            String unicodeVersion = comFile.getUnicodeVersion();
            int[] tagsArray = comFile.getTagList();
            List<Integer> presentTags = new ArrayList<>();
            for (int tag : tagsArray) {
                presentTags.add(tag);
            }
            
            // If tag list is null or empty, try to extract from raw data
            if (presentTags == null || presentTags.isEmpty()) {
                presentTags = extractTagsFromData(data);
            }
            
            EFCOMInfo info = new EFCOMInfo();
            info.setLdsVersion(ldsVersion);
            info.setUnicodeVersion(unicodeVersion);
            info.setPresentTags(presentTags);
            
            return info;
        } catch (Exception e) {
            throw new IOException("Failed to parse EF.COM: " + e.getMessage(), e);
        }
    }

    /**
     * Fallback: extract tags from raw data if COMFile.getTagList() returns empty.
     * COM tag list is typically at offset 0x0C-0x13 in a standard EF.COM.
     */
    private static List<Integer> extractTagsFromData(byte[] data) {
        List<Integer> tags = new ArrayList<>();
        // Look for tag list (5C tag followed by length and values)
        for (int i = 0; i < data.length - 2; i++) {
            if ((data[i] & 0xFF) == 0x5C) {
                int len = data[i + 1] & 0xFF;
                for (int j = 0; j < len && i + 2 + j < data.length; j++) {
                    tags.add(data[i + 2 + j] & 0xFF);
                }
                break;
            }
        }
        return tags;
    }
}
