package com.passport.lds.builder;

import org.jmrtd.lds.icao.DG1File;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Dg1BuilderTest {

    @Test
    void buildsValidDg1TlvFromComponents() throws Exception {
        byte[] dg1 = DG1Builder.buildFromComponents(
                "E12345678", "900101", "300101", "DOE", "JOHN", "CHN");

        assertEquals(0x61, dg1[0] & 0xFF, "DG1 outer tag must be 0x61");
        assertEquals(0x5F, dg1[2] & 0xFF, "DG1 inner tag must be 0x5F1F");
        assertEquals(0x1F, dg1[3] & 0xFF);

        int length = dg1[4] & 0xFF;
        assertEquals(88, length, "TD3 MRZ must be 88 chars (2 x 44)");
        String mrz = new String(dg1, 5, length, StandardCharsets.US_ASCII);
        assertEquals(88, mrz.length());
        assertTrue(mrz.startsWith("P<CHN"));
        assertEquals(44, mrz.substring(44).length());

        String line2 = mrz.substring(44);
        assertEquals("E12345678", line2.substring(0, 9));
        assertTrue(Character.isDigit(line2.charAt(43)), "composite check digit must be numeric");

        // JMRTD must be able to parse the generated DG1 (this also validates check digits)
        DG1File parsed = new DG1File(new ByteArrayInputStream(dg1));
        assertEquals(88, parsed.getMRZInfo().toString().replaceAll("\\s", "").length());
    }

    @Test
    void rejectsBacOnlyMrzForDg1() {
        IllegalArgumentException ex = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> DG1Builder.buildFromRawMrz("CSCA32732010<2901178<8108038<2"));
        assertTrue(ex.getMessage().contains("88") || ex.getMessage().contains("90"));
    }

    @Test
    void preservesNinetyCharChinaMrzVerbatim() throws Exception {
        // 30 chars of BAC key + 60 chars of name fields, as used by CS/CD cards.
        String key = "CSCA32732010<2901178<8108038<2";
        String names = "LI<<AOSHEN";
        String mrz = key + names + "<".repeat(90 - key.length() - names.length());
        assertEquals(90, mrz.length());

        byte[] dg1 = DG1Builder.buildFromRawMrz(mrz);

        assertEquals(0x61, dg1[0] & 0xFF, "DG1 outer tag must be 0x61");
        assertEquals(0x5F, dg1[2] & 0xFF, "DG1 inner tag must be 0x5F1F");
        assertEquals(0x1F, dg1[3] & 0xFF);
        assertEquals(90, dg1[4] & 0xFF, "a 90-char MRZ must stay 90 chars");
        assertEquals(95, dg1.length, "61 5D 5F 1F 5A + 90 chars");
        assertEquals(mrz, new String(dg1, 5, 90, StandardCharsets.US_ASCII),
                "DG1 must carry the MRZ verbatim (no TD3 conversion)");
    }
}
