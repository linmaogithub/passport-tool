package com.passport.enhanced;

/**
 * Enumeration of Data Group (DG) types for passport.
 * Each DG corresponds to a specific EF (Elementary File) on the card.
 */
public enum DGType {

    /** Data Group 1 - MRZ (Machine Readable Zone) data */
    DG1,

    /** Data Group 2 - Face image / biometric data */
    DG2,

    /** Data Group 3 - Fingerprint data (requires EAC) */
    DG3,

    /** Data Group 4 - Iris data (requires EAC) */
    DG4,

    /** Data Group 5 - Portrait image */
    DG5,

    /** Data Group 6 - Reserved for future use */
    DG6,

    /** Data Group 7 - Signature / typical marks */
    DG7,

    /** Data Group 8 - Data features */
    DG8,

    /** Data Group 9 - Structure features */
    DG9,

    /** Data Group 10 - Subscriber information */
    DG10,

    /** Data Group 11 - Additional personal data */
    DG11,

    /** Data Group 12 - Additional document data */
    DG12,

    /** Data Group 13 - Optional data */
    DG13,

    /** Data Group 14 - EAC (Extended Access Control) data */
    DG14,

    /** Data Group 15 - Active Authentication (AA) data */
    DG15,

    /** SOD - Security Object Document (signature over DGs) */
    SOD,

    /** COM - Common data */
    COM,

    /** CVCA - CVCA certificate data */
    CVCA;

    /**
     * Get the EF FID (File Identifier) for this DG type.
     * @return FID as short value
     */
    public short getFid() {
        switch (this) {
            case DG1:
                return APDUConstants.EF_DG1_FID;
            case DG2:
                return APDUConstants.EF_DG2_FID;
            case DG3:
                return APDUConstants.EF_DG3_FID;
            case DG4:
                return APDUConstants.EF_DG4_FID;
            case DG5:
                return APDUConstants.EF_DG5_FID;
            case DG6:
                return APDUConstants.EF_DG6_FID;
            case DG7:
                return APDUConstants.EF_DG7_FID;
            case DG8:
                return APDUConstants.EF_DG8_FID;
            case DG9:
                return APDUConstants.EF_DG9_FID;
            case DG10:
                return APDUConstants.EF_DG10_FID;
            case DG11:
                return APDUConstants.EF_DG11_FID;
            case DG12:
                return APDUConstants.EF_DG12_FID;
            case DG13:
                return APDUConstants.EF_DG13_FID;
            case DG14:
                return APDUConstants.EF_DG14_FID;
            case DG15:
                return APDUConstants.EF_DG15_FID;
            case SOD:
                return APDUConstants.EF_SOD_FID;
            case COM:
                return APDUConstants.EF_COM_FID;
            case CVCA:
                return APDUConstants.EF_CVCA_FID;
            default:
                return 0;
        }
    }

    /**
     * Get the LDS tag (the first tag byte used in EF.COM tag list and DG TLV).
     * <p>
     * Note: this is not the same as the file identifier. DG1=0x61, DG2=0x75,
     * DG11=0x6B, DG12=0x6C, DG15=0x6F, SOD=0x77, COM=0x60.
     *
     * @return LDS tag, or 0 for unknown
     */
    public int getLdsTag() {
        switch (this) {
            case COM:  return 0x60;
            case DG1:  return 0x61;
            case DG2:  return 0x75;
            case DG3:  return 0x63;
            case DG4:  return 0x76;
            case DG5:  return 0x65;
            case DG6:  return 0x66;
            case DG7:  return 0x67;
            case DG8:  return 0x68;
            case DG9:  return 0x69;
            case DG10: return 0x6A;
            case DG11: return 0x6B;
            case DG12: return 0x6C;
            case DG13: return 0x6D;
            case DG14: return 0x6E;
            case DG15: return 0x6F;
            case SOD:  return 0x77;
            default:   return 0;
        }
    }

    /**
     * Resolve a DG type from its LDS tag.
     *
     * @param tag LDS tag (e.g. 0x61 for DG1)
     * @return DGType, or null if unknown
     */
    public static DGType fromLdsTag(int tag) {
        switch (tag) {
            case 0x60: return COM;
            case 0x61: return DG1;
            case 0x75: return DG2;
            case 0x63: return DG3;
            case 0x76: return DG4;
            case 0x65: return DG5;
            case 0x66: return DG6;
            case 0x67: return DG7;
            case 0x68: return DG8;
            case 0x69: return DG9;
            case 0x6A: return DG10;
            case 0x6B: return DG11;
            case 0x6C: return DG12;
            case 0x6D: return DG13;
            case 0x6E: return DG14;
            case 0x6F: return DG15;
            case 0x77: return SOD;
            default:   return null;
        }
    }

    /**
     * Get the recommended default size for this DG type.
     * @return size in bytes
     */
    public short getRecommendedSize() {
        switch (this) {
            case DG1:
                return APDUConstants.DEFAULT_DG1_SIZE;
            case DG2:
                return APDUConstants.DEFAULT_DG2_SIZE;
            case DG11:
                return APDUConstants.DEFAULT_DG11_SIZE;
            case DG12:
                return APDUConstants.DEFAULT_DG12_SIZE;
            case DG15:
                return APDUConstants.DEFAULT_DG15_SIZE;
            case SOD:
                return APDUConstants.DEFAULT_SOD_SIZE;
            case COM:
                return 64;
            default:
                return 1024;
        }
    }

    /**
     * Check if this DG type requires EAC (Extended Access Control).
     * @return true if EAC is required
     */
    public boolean requiresEAC() {
        return this == DG3 || this == DG4;
    }

    /**
     * Check if this DG type is a biometric data group.
     * @return true if biometric DG
     */
    public boolean isBiometric() {
        return this == DG2 || this == DG3 || this == DG4;
    }

    /**
     * Get DGType from FID.
     * @param fid file identifier
     * @return DGType, or null if not found
     */
    public static DGType fromFid(short fid) {
        switch (fid) {
            case APDUConstants.EF_DG1_FID:
                return DG1;
            case APDUConstants.EF_DG2_FID:
                return DG2;
            case APDUConstants.EF_DG3_FID:
                return DG3;
            case APDUConstants.EF_DG4_FID:
                return DG4;
            case APDUConstants.EF_DG5_FID:
                return DG5;
            case APDUConstants.EF_DG6_FID:
                return DG6;
            case APDUConstants.EF_DG7_FID:
                return DG7;
            case APDUConstants.EF_DG8_FID:
                return DG8;
            case APDUConstants.EF_DG9_FID:
                return DG9;
            case APDUConstants.EF_DG10_FID:
                return DG10;
            case APDUConstants.EF_DG11_FID:
                return DG11;
            case APDUConstants.EF_DG12_FID:
                return DG12;
            case APDUConstants.EF_DG13_FID:
                return DG13;
            case APDUConstants.EF_DG14_FID:
                return DG14;
            case APDUConstants.EF_DG15_FID:
                return DG15;
            case APDUConstants.EF_SOD_FID:
                return SOD;
            case APDUConstants.EF_COM_FID:
                return COM;
            case APDUConstants.EF_CVCA_FID:
                return CVCA;
            default:
                return null;
        }
    }

    /**
     * Get the display name for this DG type.
     * @return human-readable name
     */
    public String getDisplayName() {
        switch (this) {
            case DG1:
                return "Data Group 1 (MRZ)";
            case DG2:
                return "Data Group 2 (Face)";
            case DG3:
                return "Data Group 3 (Fingerprint)";
            case DG4:
                return "Data Group 4 (Iris)";
            case DG5:
                return "Data Group 5 (Portrait)";
            case DG11:
                return "Data Group 11 (Additional Personal)";
            case DG12:
                return "Data Group 12 (Additional Document)";
            case DG15:
                return "Data Group 15 (Active Authentication)";
            case SOD:
                return "Security Object Document";
            case COM:
                return "Common Data";
            case CVCA:
                return "CVCA Certificate";
            default:
                return name();
        }
    }
}