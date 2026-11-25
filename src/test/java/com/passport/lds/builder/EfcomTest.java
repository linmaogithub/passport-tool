package com.passport.lds.builder;

import com.passport.enhanced.DGType;
import com.passport.lds.model.EFCOMInfo;
import com.passport.lds.parser.EFCOMParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EfcomTest {

    @Test
    void roundTripUsesCorrectTags() throws Exception {
        List<Integer> tags = List.of(0x61, 0x75, 0x6B, 0x6C, 0x6F, 0x77);

        byte[] com = EFCOMBuilder.generate(tags);
        EFCOMInfo info = EFCOMParser.parse(com);

        assertEquals("1.7", info.getLdsVersion());
        assertEquals("4.0.0", info.getUnicodeVersion());
        assertEquals(tags, info.getPresentTags());

        assertTrue(info.getTagDescription(0x61).contains("Data Group 1"));
        assertTrue(info.getTagDescription(0x75).contains("Data Group 2"));
        assertTrue(info.getTagDescription(0x6B).contains("Data Group 11"));
        assertEquals("Common Data", info.getTagDescription(0x60));
        assertTrue(info.getTagDescription(0x99).startsWith("Unknown"));
    }

    @Test
    void defaultTagListDoesNotContainCom() {
        List<Integer> tags = EFCOMBuilder.getDefaultTagList();

        assertFalse(tags.contains(0x60), "COM must not be listed as a data group");
        assertTrue(tags.contains(DGType.DG1.getLdsTag()));
        assertTrue(tags.contains(DGType.DG2.getLdsTag()));
        assertTrue(tags.contains(DGType.DG15.getLdsTag()));
        assertTrue(tags.contains(DGType.SOD.getLdsTag()));
    }

    @Test
    void scanDirectoryFindsOnlyExistingDgs(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("dg1.bin"), "x");
        Files.writeString(dir.resolve("dg2.bin"), "x");
        Files.writeString(dir.resolve("dg15.bin"), "x");

        List<Integer> tags = EFCOMBuilder.scanDirectoryForTags(dir.toString());

        assertEquals(List.of(DGType.DG1.getLdsTag(), DGType.DG2.getLdsTag(),
                DGType.DG15.getLdsTag()), tags);
        assertFalse(tags.contains(0x60));
        assertFalse(tags.contains(DGType.DG11.getLdsTag()));
    }

    /** Mirrors what {@code init --with-com} does: 0x60 goes first, length becomes 27. */
    @Test
    void withComPutsComFirstInTheTagList() throws Exception {
        List<Integer> tags = new java.util.ArrayList<>(List.of(
                DGType.DG1.getLdsTag(), DGType.DG2.getLdsTag(), DGType.DG11.getLdsTag(),
                DGType.DG12.getLdsTag(), DGType.DG15.getLdsTag(), DGType.SOD.getLdsTag()));
        tags.add(0, DGType.COM.getLdsTag());

        byte[] com = EFCOMBuilder.generate(tags);
        EFCOMInfo info = EFCOMParser.parse(com);

        assertEquals(27, com.length, "7 tags -> 60 19 + 25-byte body");
        assertEquals(0x60, com[0] & 0xFF);
        assertEquals(tags, info.getPresentTags());
        assertEquals("Common Data", info.getTagDescription(info.getPresentTags().get(0)));
    }
}
