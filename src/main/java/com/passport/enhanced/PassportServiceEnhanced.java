package com.passport.enhanced;

import javax.smartcardio.CardChannel;
import javax.smartcardio.CardException;
import java.util.Arrays;
import java.io.ByteArrayOutputStream;

/**
 * High-level passport service for writing data groups.
 * Wraps APDUDispatch and FileSystemManager to provide easy-to-use write methods.
 */
public class PassportServiceEnhanced {

    private final APDUDispatch dispatcher;
    private final FileSystemManager fsManager;

    /**
     * Constructor.
     * @param channel card channel for APDU communication
     */
    public PassportServiceEnhanced(CardChannel channel) {
        this.dispatcher = new APDUDispatch(channel);
        this.fsManager = new FileSystemManager(dispatcher);
    }

    /**
     * Constructor with existing dispatcher.
     * @param dispatcher APDUDispatch instance
     */
    public PassportServiceEnhanced(APDUDispatch dispatcher) {
        this.dispatcher = dispatcher;
        this.fsManager = new FileSystemManager(dispatcher);
    }

    /**
     * Get the APDUDispatch instance.
     * @return dispatcher
     */
    public APDUDispatch getDispatcher() {
        return dispatcher;
    }

    /**
     * Get the FileSystemManager instance.
     * @return file system manager
     */
    public FileSystemManager getFileSystemManager() {
        return fsManager;
    }

    /**
     * Write a single DG to the card.
     * @param dgType the DG type to write
     * @param data the data to write
     * @param options write options
     * @throws CardException if operation fails
     */
    public void writeDG(DGType dgType, byte[] data, WriteOptions options) throws CardException {
        short fid = dgType.getFid();

        if (options.isVerbose()) {
            System.out.println("Writing " + dgType.getDisplayName() + " (" +
                    Integer.toHexString(fid) + "), size: " + data.length + " bytes");
        }

        // Ensure file exists
        if (options.isCreateIfMissing()) {
            short size = (short) Math.max(data.length, dgType.getRecommendedSize());
            fsManager.ensureFileExists(fid, size);
        }

        // Select the file
        dispatcher.selectEF(fid);

        // Write data
        int written = dispatcher.updateBinary(0, data);

        if (options.isVerbose()) {
            System.out.println("  Written " + written + " bytes");
        }

        // Verify if requested
        if (options.isVerifyAfterWrite()) {
            verifyWrite(fid, data, options);
        }
    }

    /**
     * Write DG1 (MRZ data) - special case uses PUT DATA for initialization.
     * Note: This is only needed for initial card personalization.
     * @param mrzData 21-byte MRZ data (docNr 9 + dob 6 + doe 6)
     * @param options write options
     * @throws CardException if operation fails
     */
    public void writeDG1RawMRZ(byte[] mrzData, WriteOptions options) throws CardException {
        if (mrzData.length != APDUConstants.MRZ_RAW_LENGTH) {
            throw new IllegalArgumentException("MRZ data must be exactly 21 bytes, got " + mrzData.length);
        }

        if (options.isVerbose()) {
            System.out.println("Initializing DG1 with MRZ (21 bytes)");
        }

        // PUT DATA creates DG1 and derives BAC keys
        dispatcher.putData(
                APDUConstants.PUT_DATA_MRZ_TAG_P1,
                APDUConstants.PUT_DATA_MRZ_TAG_P2,
                mrzData
        );

        if (options.isVerbose()) {
            System.out.println("  DG1 initialized successfully");
        }
    }

    /**
     * Write all DGs from a data provider.
     * @param dataProvider provides DG data
     * @param options write options
     * @throws CardException if any write fails
     */
    public void writeAll(DGDataProvider dataProvider, WriteOptions options) throws CardException {
        DGType[] dgs = {
                DGType.DG1, DGType.DG2, DGType.DG11, DGType.DG12, DGType.DG15, DGType.SOD
        };

        for (DGType dg : dgs) {
            byte[] data = dataProvider.getData(dg);
            if (data != null && data.length > 0) {
                if (dg == DGType.DG1) {
                    // DG1 requires special handling - but only for MRZ initialization
                    // For full DG1.bin, use normal writeDG
                    writeDG(dg, data, options);
                } else {
                    writeDG(dg, data, options);
                }
            } else if (options.isVerbose()) {
                System.out.println("Skipping " + dg.getDisplayName() + " - no data provided");
            }
        }
    }

    /**
     * Verify that data was written correctly.
     * @param fid file identifier
     * @param expectedData expected data
     * @param options write options
     * @throws CardException if verification fails
     */
    private void verifyWrite(short fid, byte[] expectedData, WriteOptions options) throws CardException {
        dispatcher.selectEF(fid);
        byte[] readData = dispatcher.readBinary(0, expectedData.length);

        if (!Arrays.equals(expectedData, readData)) {
            throw new CardException("Verification failed for FID " +
                    Integer.toHexString(fid) + ": data mismatch");
        }

        if (options.isVerbose()) {
            System.out.println("  Verification passed");
        }
    }

    /**
     * Read a DG from the card.
     * @param dgType the DG type to read
     * @return data read from the card
     * @throws CardException if operation fails
     */
    public byte[] readDG(DGType dgType) throws CardException {
        short fid = dgType.getFid();
        dispatcher.selectEF(fid);

        // Read up to 256 bytes at a time until no more data
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int offset = 0;
        while (true) {
            byte[] chunk = dispatcher.readBinary(offset, 256);
            if (chunk.length == 0) {
                break;
            }
            baos.write(chunk, 0, chunk.length);
            offset += chunk.length;
            if (chunk.length < 256) {
                // Last chunk, we're done
                break;
            }
        }
        return baos.toByteArray();
    }

    /**
     * Check if a DG exists on the card.
     * @param dgType the DG type to check
     * @return true if exists
     * @throws CardException if communication error
     */
    public boolean dgExists(DGType dgType) throws CardException {
        return fsManager.fileExists(dgType.getFid());
    }

    /**
     * Interface for providing DG data.
     */
    public interface DGDataProvider {
        /**
         * Get data for a specific DG type.
         * @param dgType the DG type
         * @return byte array of data, or null if not available
         */
        byte[] getData(DGType dgType);
    }

    /**
     * Simple DGDataProvider implementation using a directory of .bin files.
     */
    public static class DirectoryDataProvider implements DGDataProvider {
        private final java.nio.file.Path directory;
        private final boolean verbose;

        public DirectoryDataProvider(java.nio.file.Path directory, boolean verbose) {
            this.directory = directory;
            this.verbose = verbose;
        }

        @Override
        public byte[] getData(DGType dgType) {
            String fileName = getFileName(dgType);
            java.nio.file.Path filePath = directory.resolve(fileName);

            if (!java.nio.file.Files.exists(filePath)) {
                if (verbose) {
                    System.out.println("File not found: " + filePath);
                }
                return null;
            }

            try {
                byte[] data = java.nio.file.Files.readAllBytes(filePath);
                if (verbose) {
                    System.out.println("Loaded " + fileName + ": " + data.length + " bytes");
                }
                return data;
            } catch (java.io.IOException e) {
                if (verbose) {
                    System.err.println("Failed to read " + fileName + ": " + e.getMessage());
                }
                return null;
            }
        }

        private String getFileName(DGType dgType) {
            switch (dgType) {
                case DG1: return "dg1.bin";
                case DG2: return "dg2.bin";
                case DG11: return "dg11.bin";
                case DG12: return "dg12.bin";
                case DG15: return "dg15.bin";
                case SOD: return "sod.bin";
                default: return dgType.name().toLowerCase() + ".bin";
            }
        }
    }
}