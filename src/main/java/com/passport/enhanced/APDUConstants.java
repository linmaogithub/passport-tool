package com.passport.enhanced;

/**
 * APDU constants for passport applet communication.
 * Contains CLA, INS, FID, SW, and other constants used in APDU construction.
 */
public final class APDUConstants {

    private APDUConstants() {
        // Private constructor to prevent instantiation
    }

    // ==================== CLA (Class Byte) ====================

    /** Standard CLA for ISO 7816-4 commands */
    public static final byte CLA_ISO7816 = 0x00;

    /** CLA for Secure Messaging (protected APDU) */
    public static final byte CLA_PROTECTED = 0x0C;

    // ==================== INS (Instruction Byte) ====================

    /** SELECT FILE command */
    public static final byte INS_SELECT = (byte)0xA4;

    /** READ BINARY command */
    public static final byte INS_READ_BINARY = (byte)0xB0;

    /** UPDATE BINARY command */
    public static final byte INS_UPDATE_BINARY = (byte)0xD6;

    /** PUT DATA command (for MRZ initialization) */
    public static final byte INS_PUT_DATA = (byte)0xDA;

    /** CREATE FILE command */
    public static final byte INS_CREATE_FILE = (byte)0xE0;

    /** GET CHALLENGE command (BAC/EAC) */
    public static final byte INS_GET_CHALLENGE = (byte)0x84;

    /** EXTERNAL AUTHENTICATE command (BAC/EAC) */
    public static final byte INS_EXTERNAL_AUTHENTICATE = (byte)0x82;

    /** INTERNAL AUTHENTICATE command (Active Authentication) */
    public static final byte INS_INTERNAL_AUTHENTICATE = (byte)0x88;

    /** MSE (Manage Security Environment) for EAC */
    public static final byte INS_MSE = (byte)0x22;

    /** PSO (Perform Security Operation) for EAC */
    public static final byte INS_PSO = (byte)0x2A;

    // ==================== P1/P2 Parameters ====================

    /** SELECT: Select by DF name (AID) */
    public static final byte SELECT_BY_AID_P1 = 0x04;
    public static final byte SELECT_BY_AID_P2 = 0x00;

    /** SELECT: Select by FID (File Identifier) */
    public static final byte SELECT_BY_FID_P1 = 0x02;
    public static final byte SELECT_BY_FID_P2 = 0x0C;

    /** PUT DATA: MRZ tag (0x62) */
    public static final byte PUT_DATA_MRZ_TAG_P1 = 0x00;
    public static final byte PUT_DATA_MRZ_TAG_P2 = 0x62;

    /** CREATE FILE: Fixed P1/P2 for file creation */
    public static final byte CREATE_FILE_P1 = 0x00;
    public static final byte CREATE_FILE_P2 = 0x00;

    /** CREATE FILE: Template tag (0x63) */
    public static final byte CREATE_FILE_TEMPLATE_TAG = 0x63;

    /** CREATE FILE: Length of FID + size (4 bytes) */
    public static final byte CREATE_FILE_DATA_LENGTH = 0x04;

    // ==================== EF (Elementary File) FIDs ====================

    /** EF_DG1 - Data Group 1 (MRZ data) */
    public static final short EF_DG1_FID = 0x0101;

    /** EF_DG2 - Data Group 2 (Face image / biometric) */
    public static final short EF_DG2_FID = 0x0102;

    /** EF_DG3 - Data Group 3 (Fingerprint) - requires EAC */
    public static final short EF_DG3_FID = 0x0103;

    /** EF_DG4 - Data Group 4 (Iris) - requires EAC */
    public static final short EF_DG4_FID = 0x0104;

    /** EF_DG5 - Data Group 5 (Portrait) */
    public static final short EF_DG5_FID = 0x0105;

    /** EF_DG6 - Data Group 6 (Reserved) */
    public static final short EF_DG6_FID = 0x0106;

    /** EF_DG7 - Data Group 7 (Signature) */
    public static final short EF_DG7_FID = 0x0107;

    /** EF_DG8 - Data Group 8 (Data features) */
    public static final short EF_DG8_FID = 0x0108;

    /** EF_DG9 - Data Group 9 (Structure features) */
    public static final short EF_DG9_FID = 0x0109;

    /** EF_DG10 - Data Group 10 (Subscriber info) */
    public static final short EF_DG10_FID = 0x010A;

    /** EF_DG11 - Data Group 11 (Additional personal data) */
    public static final short EF_DG11_FID = 0x010B;

    /** EF_DG12 - Data Group 12 (Additional document data) */
    public static final short EF_DG12_FID = 0x010C;

    /** EF_DG13 - Data Group 13 (Optional data) */
    public static final short EF_DG13_FID = 0x010D;

    /** EF_DG14 - Data Group 14 (EAC data) */
    public static final short EF_DG14_FID = 0x010E;

    /** EF_DG15 - Data Group 15 (Active Authentication data) */
    public static final short EF_DG15_FID = 0x010F;

    /** EF_SOD - Security Object Document (signature over DGs) */
    public static final short EF_SOD_FID = 0x011D;

    /** EF_COM - Common data */
    public static final short EF_COM_FID = 0x011E;

    /** EF_CVCA - CVCA certificate file */
    public static final short EF_CVCA_FID = 0x011C;

    // ==================== Status Words (SW1 SW2) ====================

    /** Command successful */
    public static final int SW_SUCCESS = 0x9000;

    /** Command successful (bytes remaining) */
    public static final int SW_SUCCESS_BYTES_REMAINING = 0x9000;

    /** File not found */
    public static final int SW_FILE_NOT_FOUND = 0x6A82;

    /** Security status not satisfied (BAC required) */
    public static final int SW_SECURITY_STATUS_NOT_SATISFIED = 0x6982;

    /** Conditions of use not satisfied */
    public static final int SW_CONDITIONS_NOT_SATISFIED = 0x6985;

    /** Instruction not supported */
    public static final int SW_INS_NOT_SUPPORTED = 0x6D00;

    /** Wrong length (LC or LE incorrect) */
    public static final int SW_WRONG_LENGTH = 0x6700;

    /** Incorrect P1/P2 parameters */
    public static final int SW_INCORRECT_P1P2 = 0x6A86;

    /** File full (no space left) */
    public static final int SW_FILE_FULL = 0x6A84;

    /** Data invalid (wrong format) */
    public static final int SW_DATA_INVALID = 0x6984;

    /** Reference data not found */
    public static final int SW_REFERENCE_DATA_NOT_FOUND = 0x6A88;

    /** Wrong data (TLV parsing error) */
    public static final int SW_WRONG_DATA = 0x6A80;

    /** Internal error in applet */
    public static final int SW_INTERNAL_ERROR = 0x6D66;

    // ==================== Default File Sizes (bytes) ====================

    /** Recommended size for DG1 (MRZ + TLV overhead) */
    public static final short DEFAULT_DG1_SIZE = 128;

    /** Recommended size for DG2 (face image, varies) */
    public static final short DEFAULT_DG2_SIZE = 8192;

    /** Recommended size for DG11 (additional personal data) */
    public static final short DEFAULT_DG11_SIZE = 1024;

    /** Recommended size for DG12 (additional document data) */
    public static final short DEFAULT_DG12_SIZE = 1024;

    /** Recommended size for DG15 (AA public key) */
    public static final short DEFAULT_DG15_SIZE = 512;

    /** Recommended size for SOD (signature) */
    public static final short DEFAULT_SOD_SIZE = 2048;

    /** Maximum data per UPDATE BINARY command (ISO 7816-4 limit) */
    public static final short MAX_UPDATE_BINARY_LEN = 255;

    /** Maximum data per READ BINARY command */
    public static final short MAX_READ_BINARY_LEN = 256;

    // ==================== MRZ / BAC Related ====================

    /** Length of MRZ data for PUT DATA (9 + 6 + 6 = 21 bytes) */
    public static final short MRZ_RAW_LENGTH = 21;

    /** Length of document number field in MRZ */
    public static final short MRZ_DOC_NR_LEN = 9;

    /** Length of date of birth field in MRZ */
    public static final short MRZ_DOB_LEN = 6;

    /** Length of date of expiry field in MRZ */
    public static final short MRZ_DOE_LEN = 6;

    /** Length of random challenge (BAC/EAC) */
    public static final short RND_LENGTH = 8;

    /** Length of MAC (Message Authentication Code) */
    public static final short MAC_LENGTH = 8;

    /** Length of DES key (8 bytes for single, 16 for triple) */
    public static final short KEY_LENGTH = 16;

    /** Length of keying material */
    public static final short KEYMATERIAL_LENGTH = 16;
}