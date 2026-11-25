package com.passport.lds.mrz.parser;

import java.util.ArrayList;
import java.util.List;

public class MrzParserFactory {
    private static final List<MrzParser> parsers = new ArrayList<>();
    
    static {
        // Register parsers in priority order (specific first)
        parsers.add(new ChinaMrzParser());
        // parsers.add(new IcaoMrzParser()); // TODO: add later
    }
    
    public static MrzParser getParser(String rawMrz) {
        for (MrzParser parser : parsers) {
            if (parser.supports(rawMrz)) {
                try {
                    parser.parse(rawMrz);
                    return parser;
                } catch (Exception e) {
                    // Continue to next parser
                }
            }
        }
        return null;
    }
    
    public static void registerParser(MrzParser parser) {
        parsers.add(0, parser);
    }
}
