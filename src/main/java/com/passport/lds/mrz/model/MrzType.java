package com.passport.lds.mrz.model;

public enum MrzType {
    TD1,            // 3 lines x 30 chars (standard)
    TD2,            // 2 lines x 36 chars
    TD3,            // 2 lines x 44 chars (standard passport)
    CHN_30_CS,      // China CS 30-char
    CHN_30_CD,      // China CD 30-char
    CHN_90_CS,      // China CS 90-char
    CHN_90_CD,      // China CD 90-char
    CHN_90_CT,      // China CT 90-char (Taiwan)
    CHN_90_CR,      // China CR 90-char (Hong Kong/Macao Chinese)
    CHN_90_CF,      // China CF 90-char (Hong Kong/Macao non-Chinese)
    UNKNOWN;

    public static MrzType fromRawMrz(String rawMrz) {
        if (rawMrz == null) return UNKNOWN;
        String trimmed = rawMrz.replaceAll("\\s+", "");

        if (trimmed.length() == 30) {
            String prefix = trimmed.substring(0, 2);
            if (prefix.equals("CS")) return CHN_30_CS;
            if (prefix.equals("CD")) return CHN_30_CD;
            return UNKNOWN;
        }

        if (trimmed.length() == 90) {
            String prefix = trimmed.substring(0, 2);
            if (prefix.equals("CS")) return CHN_90_CS;
            if (prefix.equals("CD")) return CHN_90_CD;
            if (prefix.equals("CT")) return CHN_90_CT;
            if (prefix.equals("CR")) return CHN_90_CR;
            if (prefix.equals("CF")) return CHN_90_CF;
            return TD1;  // Standard 90-char TD1
        }

        if (trimmed.length() == 88) return TD3;
        if (trimmed.length() == 72) return TD2;

        return UNKNOWN;
    }
}