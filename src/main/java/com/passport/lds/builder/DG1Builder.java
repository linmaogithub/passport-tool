package com.passport.lds.builder;

import com.passport.lds.mrz.parser.MrzParser;
import com.passport.lds.mrz.parser.MrzParserFactory;
import com.passport.lds.util.TLVUtil;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

public class DG1Builder {
    
    /**
     * Build DG1 binary from raw MRZ string
     * @param rawMrz raw MRZ string (e.g., 90-char China format)
     * @return DG1 binary data (TLV format)
     */
    /**
     * Build DG1 binary from a raw MRZ string.
     *
     * <p>DG1 carries the MRZ in whatever layout the document family uses, and
     * both layouts are found in the field:</p>
     * <ul>
     *   <li>88 characters - TD3 (passports, 2 x 44)</li>
     *   <li>90 characters - TD1 (ID cards, 3 x 30) or the Chinese
     *       CS/CD/CT/CR/CF form, whose first 30 characters are the BAC key
     *       string followed by 60 characters of name fields</li>
     * </ul>
     *
     * <p>The MRZ is wrapped verbatim. Converting 90 to 88 would break the
     * correspondence between DG1 and the MRZ the card was personalised with,
     * so the two layouts are never converted into each other.</p>
     *
     * @param rawMrz raw MRZ string (88 or 90 characters, whitespace ignored)
     * @return DG1 binary data (TLV format)
     */
    public static byte[] buildFromRawMrz(String rawMrz) throws Exception {
        String cleaned = rawMrz.replaceAll("\\s+", "");
        MrzParser parser = MrzParserFactory.getParser(cleaned);
        if (parser == null) {
            throw new IllegalArgumentException("No MRZ parser found for: " + cleaned);
        }

        int len = cleaned.length();
        if (len != 88 && len != 90) {
            throw new IllegalArgumentException(
                    "DG1 requires an 88-char TD3 or 90-char TD1/China MRZ (with name fields); " +
                    "got " + len + " characters. A 30-char BAC-only MRZ cannot produce DG1.");
        }

        return wrapMRZForDG1(cleaned.getBytes(StandardCharsets.US_ASCII));
    }
    
    /**
     * Wrap MRZ data into DG1 TLV format
     * Structure: 0x61 (tag) + length + 0x5F1F (MRZ tag) + length + MRZ data
     */
    private static byte[] wrapMRZForDG1(byte[] mrzData) {
        // Sub-tag 0x5F1F with MRZ data
        byte[] subTag = TLVUtil.encodeTwoByteTag(0x5F1F, mrzData);
        
        // Outer tag 0x61
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        baos.write(0x61);
        if (subTag.length < 128) {
            baos.write(subTag.length);
        } else {
            baos.write(0x80 | ((subTag.length >> 8) & 0xFF));
            baos.write(subTag.length & 0xFF);
        }
        baos.write(subTag, 0, subTag.length);
        
        return baos.toByteArray();
    }
    
    /**
     * Build DG1 binary from structured components
     * @param documentNumber 9-digit document number
     * @param birthDate 6-digit birth date (YYMMDD)
     * @param expiryDate 6-digit expiry date (YYMMDD)
     * @param surname Surname (last name)
     * @param givenNames Given names (first name)
     * @param nationality Nationality (3-letter code, default "CHN")
     * @return DG1 binary data
     */
    public static byte[] buildFromComponents(
            String documentNumber,
            String birthDate,
            String expiryDate,
            String surname,
            String givenNames,
            String nationality) throws Exception {
        
        // Build TD3 format MRZ (2 lines x 44 chars), then remove the line separator:
        // the DG1 MRZ field is a flat 88-byte string.
        String td3 = buildTD3MRZ(documentNumber, birthDate, expiryDate, surname, givenNames, nationality)
                .replaceAll("\\s+", "");
        if (td3.length() != 88) {
            throw new IllegalArgumentException("Generated TD3 MRZ must be 88 chars, got " + td3.length());
        }
        return wrapMRZForDG1(td3.getBytes(StandardCharsets.US_ASCII));
    }
    
    /**
     * Build TD3 format MRZ string (2 lines, 44 chars each)
     */
    private static String buildTD3MRZ(
            String docNumber, String birthDate, String expiryDate,
            String surname, String givenNames, String nationality) {
        
        // Ensure lengths
        if (docNumber.length() < 9) docNumber = docNumber + "<".repeat(9 - docNumber.length());
        if (nationality.length() < 3) nationality = nationality + "<".repeat(3 - nationality.length());
        if (birthDate.length() != 6) birthDate = birthDate + "<".repeat(6 - birthDate.length());
        if (expiryDate.length() != 6) expiryDate = expiryDate + "<".repeat(6 - expiryDate.length());
        
        String nameField = (surname + "<<" + givenNames).toUpperCase();
        if (nameField.length() > 39) nameField = nameField.substring(0, 39);
        nameField = nameField + "<".repeat(39 - nameField.length());
        
        // Line 1: P<CHN + nameField (39 chars) + filler
        String line1 = "P<" + nationality + nameField;
        
        // Line 2 (44 chars):
        // docNumber(9) + check(1) + nationality(3) + birthDate(6) + check(1) + sex(1)
        // + expiryDate(6) + check(1) + personalNumber(14) + personalNumberCheck(1)
        // + compositeCheck(1)
        String personalNumber = "<<<<<<<<<<<<<<";
        String withoutComposite = docNumber + computeCheckDigit(docNumber) +
                nationality +
                birthDate + computeCheckDigit(birthDate) +
                "<" +  // sex placeholder
                expiryDate + computeCheckDigit(expiryDate) +
                personalNumber + computeCheckDigit(personalNumber);

        // Composite check digit covers positions 1-10, 14-20 and 22-43 (1-based)
        String compositeSource = withoutComposite.substring(0, 10) +
                withoutComposite.substring(13, 20) +
                withoutComposite.substring(21, 43);
        char compositeCheck = computeCheckDigit(compositeSource);

        String line2 = withoutComposite + compositeCheck;

        return line1 + "\n" + line2;
    }
    
    private static char computeCheckDigit(String input) {
        int[] weights = {7, 3, 1};
        int sum = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            int val;
            if (c >= '0' && c <= '9') {
                val = c - '0';
            } else if (c >= 'A' && c <= 'Z') {
                val = 10 + (c - 'A');
            } else if (c == '<') {
                val = 0;
            } else {
                val = 0;
            }
            sum += val * weights[i % 3];
        }
        return (char) ('0' + (sum % 10));
    }
}
