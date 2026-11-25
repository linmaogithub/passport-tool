package com.passport.lds.mrz.parser;

import com.passport.lds.mrz.model.MrzComponents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChinaMrzParserTest {

    @Test
    void parses30CharacterBacMrz() throws Exception {
        ChinaMrzParser parser = new ChinaMrzParser();
        parser.parse("CSCA32732010<2901178<8108038<2");

        MrzComponents components = parser.getComponents();
        assertEquals("CA3273201", components.getDocumentNumber());
        assertEquals("810803", components.getBirthDate());
        assertEquals("290117", components.getExpiryDate());
    }
}
