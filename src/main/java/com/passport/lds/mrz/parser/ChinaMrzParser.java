package com.passport.lds.mrz.parser;

import com.passport.lds.mrz.model.MrzComponents;
import com.passport.lds.mrz.model.MrzType;

public class ChinaMrzParser implements MrzParser {

    private MrzComponents components;
    private String rawMrz;
    private String fullMrz;
    private String bacMrz;
    private MrzType detectedType;

    @Override
    public boolean supports(String rawMrz) {
        if (rawMrz == null) return false;
        String trimmed = rawMrz.replaceAll("\\s+", "");
        // Support 30-char and 90-char formats
        return trimmed.length() == 30 || trimmed.length() == 88 || trimmed.length() == 90;
    }

    @Override
    public void parse(String rawMrz) throws Exception {
        String trimmed = rawMrz.replaceAll("\\s+", "");
        this.rawMrz = trimmed;
        this.detectedType = MrzType.fromRawMrz(trimmed);

        if (trimmed.length() == 88) {
            // Standard TD3 format
            parseTD3(trimmed);
        } else if (trimmed.length() == 30) {
            // China 30-char format (CS/CD)
            parseChina30(trimmed);
        } else if (trimmed.length() == 90) {
            // China 90-char format or TD1
            parseChina90(trimmed);
        } else {
            throw new Exception("Unsupported MRZ length: " + trimmed.length());
        }
    }

    private void parseTD3(String trimmed) {
        // Standard TD3: 2 lines x 44 chars
        String line2 = trimmed.substring(44, 88);
        String docNr = line2.substring(0, 9);
        String dob = line2.substring(13, 19);
        String doe = line2.substring(21, 27);

        this.components = new MrzComponents(trimmed, MrzType.TD3);
        this.components.setDocumentNumber(docNr);
        this.components.setBirthDate(dob);
        this.components.setExpiryDate(doe);
    }

    private void parseChina30(String trimmed) {
        // China 30-char format: BAC from same 30 chars
        this.fullMrz = null;
        this.bacMrz = trimmed;

        String docNr = bacMrz.substring(2, 11);
        String dob = bacMrz.substring(21, 27);
        String doe = bacMrz.substring(13, 19);

        MrzType type = MrzType.fromRawMrz(trimmed);
        this.components = new MrzComponents(trimmed, type);
        this.components.setDocumentNumber(docNr);
        this.components.setBirthDate(dob);
        this.components.setExpiryDate(doe);
    }

    private void parseChina90(String trimmed) throws Exception {
        String prefix = trimmed.substring(0, 2);

        if (prefix.equals("CS") || prefix.equals("CD")) {
            // CS/CD 90-char: BAC from first 30 chars
            this.fullMrz = trimmed;
            this.bacMrz = trimmed.substring(0, 30);

            String docNr = bacMrz.substring(2, 11);
            String dob = bacMrz.substring(21, 27);
            String doe = bacMrz.substring(13, 19);

            MrzType type = MrzType.fromRawMrz(trimmed);
            this.components = new MrzComponents(trimmed, type);
            this.components.setDocumentNumber(docNr);
            this.components.setBirthDate(dob);
            this.components.setExpiryDate(doe);

        } else if (prefix.equals("CT") || prefix.equals("CR") || prefix.equals("CF")) {
            // CT/CR/CF 90-char: BAC using specific indices
            this.fullMrz = trimmed;
            this.bacMrz = trimmed;

            // Indices (0-based):
            // Document number: index 2-11 (9 chars)
            // Expiry date: index 15-21 (6 chars)
            // Birth date: index 23-29 (6 chars)
            String docNr = trimmed.substring(2, 11);
            String doe = trimmed.substring(15, 21);   // 修正：15-21
            String dob = trimmed.substring(23, 29);   // 23-29

            MrzType type = MrzType.fromRawMrz(trimmed);
            this.components = new MrzComponents(trimmed, type);
            this.components.setDocumentNumber(docNr);
            this.components.setBirthDate(dob);
            this.components.setExpiryDate(doe);
        } else {
            // Unknown prefix, treat as TD1?
            throw new Exception("Unknown MRZ prefix for 90-char format: " + prefix);
        }
    }

    @Override
    public MrzComponents getComponents() {
        return components;
    }

    @Override
    public MrzType getDocType() {
        return detectedType;
    }

    @Override
    public String getRawMrz() {
        return rawMrz;
    }

    public String getBacMrz() {
        return bacMrz;
    }

    public boolean hasFullMrz() {
        return fullMrz != null;
    }

    public String getFullMrz() {
        return fullMrz;
    }

    public String toTD3() {
        if (fullMrz == null) {
            return null;
        }
        // Same as before
        StringBuilder sb = new StringBuilder();
        String docType = fullMrz.substring(0, 2);
        if (docType.equals("CS")) {
            sb.append("W<");
        } else if (docType.equals("CD")) {
            sb.append("D<");
        } else {
            sb.append("P<");
        }
        sb.append("CHN");
        sb.append(fullMrz.substring(42, 60));
        sb.append("<".repeat(21));
        sb.append("\n");
        sb.append(fullMrz.substring(2, 12));
        sb.append("CHN");
        sb.append(fullMrz.substring(21, 28));
        sb.append(fullMrz.charAt(60));
        sb.append(fullMrz.substring(13, 20));
        sb.append(fullMrz.substring(30, 42));
        sb.append("<<<0");
        return sb.toString();
    }
}