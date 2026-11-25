package com.passport.lds.mrz.parser;

import com.passport.lds.mrz.model.MrzComponents;
import com.passport.lds.mrz.model.MrzType;

public interface MrzParser {
    /**
     * Parse raw MRZ string
     */
    void parse(String rawMrz) throws Exception;
    
    /**
     * Get MRZ components for BAC
     */
    MrzComponents getComponents();
    
    /**
     * Get document type
     */
    MrzType getDocType();
    
    /**
     * Get raw MRZ string (for DG1 writing)
     */
    String getRawMrz();
    
    /**
     * Check if parser supports this MRZ
     */
    boolean supports(String rawMrz);
}
