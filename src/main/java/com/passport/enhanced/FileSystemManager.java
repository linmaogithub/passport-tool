package com.passport.enhanced;

import javax.smartcardio.CardException;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages file system operations on the passport card.
 * Handles file existence checking, creation, and size management.
 * This class is a logical wrapper and does not directly communicate with the card.
 */
public class FileSystemManager {

    private final APDUDispatch dispatcher;
    private final Map<Short, Boolean> fileExistsCache;
    private boolean cacheEnabled;

    /**
     * Constructor.
     * @param dispatcher APDUDispatch instance for card communication
     */
    public FileSystemManager(APDUDispatch dispatcher) {
        this.dispatcher = dispatcher;
        this.fileExistsCache = new HashMap<>();
        this.cacheEnabled = true;
    }

    /**
     * Enable or disable file existence caching.
     * @param enabled true to enable cache (default), false to disable
     */
    public void setCacheEnabled(boolean enabled) {
        this.cacheEnabled = enabled;
        if (!enabled) {
            clearCache();
        }
    }

    /**
     * Clear the file existence cache.
     */
    public void clearCache() {
        fileExistsCache.clear();
    }

    /**
     * Check if a file exists on the card.
     * @param fid file identifier
     * @return true if file exists, false otherwise
     * @throws CardException if communication error occurs
     */
    public boolean fileExists(short fid) throws CardException {
        if (cacheEnabled && fileExistsCache.containsKey(fid)) {
            return fileExistsCache.get(fid);
        }

        boolean exists = dispatcher.fileExists(fid);
        if (cacheEnabled) {
            fileExistsCache.put(fid, exists);
        }
        return exists;
    }

    /**
     * Create a file on the card if it does not already exist.
     * @param fid file identifier
     * @param size maximum file size in bytes
     * @return true if file was created, false if it already existed
     * @throws CardException if creation fails
     */
    public boolean createFileIfNotExists(short fid, short size) throws CardException {
        if (fileExists(fid)) {
            return false;
        }
        dispatcher.createEF(fid, size);
        if (cacheEnabled) {
            fileExistsCache.put(fid, true);
        }
        return true;
    }

    /**
     * Ensure a file exists, creating it if necessary.
     * @param fid file identifier
     * @param size size to use when creating
     * @throws CardException if creation fails
     */
    public void ensureFileExists(short fid, short size) throws CardException {
        if (!fileExists(fid)) {
            dispatcher.createEF(fid, size);
            if (cacheEnabled) {
                fileExistsCache.put(fid, true);
            }
        }
    }

    /**
     * Get recommended file size for a given DG type.
     * @param dgType the DG type
     * @return recommended size in bytes
     */
    public static short getRecommendedSize(DGType dgType) {
        switch (dgType) {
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
            default:
                return 1024;
        }
    }

    /**
     * Ensure all standard DG files exist.
     * Creates DG1, DG2, DG11, DG12, DG15, and SOD with recommended sizes.
     * @throws CardException if any creation fails
     */
    public void ensureAllStandardFilesExist() throws CardException {
        ensureFileExists(APDUConstants.EF_DG1_FID, APDUConstants.DEFAULT_DG1_SIZE);
        ensureFileExists(APDUConstants.EF_DG2_FID, APDUConstants.DEFAULT_DG2_SIZE);
        ensureFileExists(APDUConstants.EF_DG11_FID, APDUConstants.DEFAULT_DG11_SIZE);
        ensureFileExists(APDUConstants.EF_DG12_FID, APDUConstants.DEFAULT_DG12_SIZE);
        ensureFileExists(APDUConstants.EF_DG15_FID, APDUConstants.DEFAULT_DG15_SIZE);
        ensureFileExists(APDUConstants.EF_SOD_FID, APDUConstants.DEFAULT_SOD_SIZE);
    }

    /**
     * Get the FID for a given DG type.
     * @param dgType the DG type
     * @return file identifier
     */
    public static short getFidForDGType(DGType dgType) {
        switch (dgType) {
            case DG1:
                return APDUConstants.EF_DG1_FID;
            case DG2:
                return APDUConstants.EF_DG2_FID;
            case DG3:
                return APDUConstants.EF_DG3_FID;
            case DG4:
                return APDUConstants.EF_DG4_FID;
            case DG11:
                return APDUConstants.EF_DG11_FID;
            case DG12:
                return APDUConstants.EF_DG12_FID;
            case DG15:
                return APDUConstants.EF_DG15_FID;
            case SOD:
                return APDUConstants.EF_SOD_FID;
            default:
                return 0;
        }
    }

    /**
     * Check if a DG type requires EAC (Extended Access Control).
     * @param dgType the DG type
     * @return true if EAC is required
     */
    public static boolean requiresEAC(DGType dgType) {
        return dgType == DGType.DG3 || dgType == DGType.DG4;
    }

    /**
     * Get file size from card (if supported by the card).
     * Note: Not all cards support reading file size directly.
     * @param fid file identifier
     * @return file size in bytes, or -1 if not available
     * @throws CardException if communication error occurs
     */
    public int getFileSize(short fid) throws CardException {
        // This is a placeholder - actual implementation depends on card
        // Some cards support SELECT with returning FCI that includes file size
        // For now, return -1 to indicate not supported
        return -1;
    }
}