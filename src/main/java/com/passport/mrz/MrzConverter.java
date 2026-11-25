package com.passport.mrz;

import com.passport.lds.mrz.parser.ChinaMrzParser;
import com.passport.lds.mrz.model.MrzComponents;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * MRZ/BAC converter.
 * Unified conversion from MRZ or BAC string to BAC components.
 */
public class MrzConverter {
    
    private String documentNumber;
    private String birthDate;
    private String expiryDate;
    private String rawMrz;
    
    private MrzConverter(String docNr, String dob, String doe) {
        this.documentNumber = docNr;
        this.birthDate = dob;
        this.expiryDate = doe;
    }
    
    public String getDocumentNumber() { return documentNumber; }
    public String getBirthDate() { return birthDate; }
    public String getExpiryDate() { return expiryDate; }
    public String getRawMrz() { return rawMrz; }
    
    /**
     * Parse from MRZ string.
     */
    public static MrzConverter fromMrz(String mrz) throws Exception {
        String cleaned = mrz.replaceAll("\\s+", "");
        ChinaMrzParser parser = new ChinaMrzParser();
        parser.parse(cleaned);
        MrzComponents comps = parser.getComponents();
        
        MrzConverter result = new MrzConverter(
            comps.getDocumentNumber(),
            comps.getBirthDate(),
            comps.getExpiryDate()
        );
        result.rawMrz = cleaned;
        return result;
    }
    
    /**
     * Parse from MRZ file.
     */
    public static MrzConverter fromMrzFile(String filePath) throws Exception {
        String content = new String(Files.readAllBytes(Paths.get(filePath))).trim();
        return fromMrz(content);
    }
    
    /**
     * Parse from BAC string (format: docNr,dob,doe).
     */
    public static MrzConverter fromBacString(String bac) throws Exception {
        String[] parts = bac.split(",");
        if (parts.length != 3) {
            throw new IllegalArgumentException("BAC string must be format: docNr,dob,doe");
        }
        return new MrzConverter(parts[0].trim(), parts[1].trim(), parts[2].trim());
    }
    
    /**
     * Parse from BAC file.
     */
    public static MrzConverter fromBacFile(String filePath) throws Exception {
        String content = new String(Files.readAllBytes(Paths.get(filePath))).trim();
        return fromBacString(content);
    }
    
    /**
     * Get BAC string (docNr,dob,doe).
     */
    public String toBacString() {
        return documentNumber + "," + birthDate + "," + expiryDate;
    }
    
    /**
     * Get BAC string for command line (--doc-nr --dob --doe).
     */
    public String[] toCommandArgs() {
        return new String[]{
            "--doc-nr", documentNumber,
            "--dob", birthDate,
            "--doe", expiryDate
        };
    }
    
    @Override
    public String toString() {
        return "MrzConverter{" +
                "documentNumber='" + documentNumber + '\'' +
                ", birthDate='" + birthDate + '\'' +
                ", expiryDate='" + expiryDate + '\'' +
                '}';
    }
}
