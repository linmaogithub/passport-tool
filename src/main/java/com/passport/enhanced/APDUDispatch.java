package com.passport.enhanced;

import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardException;

/**
 * Low-level APDU dispatcher for passport card operations.
 * Handles SELECT, UPDATE BINARY, READ BINARY, and CREATE FILE commands.
 */
public class APDUDispatch {

    private final CardChannel channel;

    /**
     * Constructor.
     * @param channel the card channel for APDU transmission
     */
    public APDUDispatch(CardChannel channel) {
        this.channel = channel;
    }

    /**
     * Get the underlying card channel.
     * @return card channel
     */
    public CardChannel getChannel() {
        return channel;
    }

    /**
     * SELECT EF by FID (File Identifier).
     * @param fid file identifier (e.g., 0x0101 for EF_DG1)
     * @throws CardException if APDU transmission fails
     */
    public void selectEF(short fid) throws CardException {
        byte p1 = APDUConstants.SELECT_BY_FID_P1;
        byte p2 = APDUConstants.SELECT_BY_FID_P2;
        byte[] data = new byte[] {
                (byte)((fid >> 8) & 0xFF),
                (byte)(fid & 0xFF)
        };
        CommandAPDU command = new CommandAPDU(
                APDUConstants.CLA_ISO7816,
                APDUConstants.INS_SELECT,
                p1, p2, data
        );
        ResponseAPDU response = channel.transmit(command);
        checkResponse(response, "SELECT EF");
    }

    /**
     * UPDATE BINARY - write data to currently selected EF.
     * Automatically handles chunking for data larger than 255 bytes.
     * @param offset starting offset within the file
     * @param data data to write
     * @return total number of bytes written
     * @throws CardException if APDU transmission fails
     */
    public int updateBinary(int offset, byte[] data) throws CardException {
        int totalWritten = 0;
        int remaining = data.length;
        int currentOffset = offset;

        while (remaining > 0) {
            int chunkSize = Math.min(remaining, APDUConstants.MAX_UPDATE_BINARY_LEN);
            byte[] chunk = new byte[chunkSize];
            System.arraycopy(data, totalWritten, chunk, 0, chunkSize);

            byte p1 = (byte)((currentOffset >> 8) & 0xFF);
            byte p2 = (byte)(currentOffset & 0xFF);

            CommandAPDU command = new CommandAPDU(
                    APDUConstants.CLA_ISO7816,
                    APDUConstants.INS_UPDATE_BINARY,
                    p1, p2, chunk
            );
            ResponseAPDU response = channel.transmit(command);
            checkResponse(response, "UPDATE BINARY at offset " + currentOffset);

            totalWritten += chunkSize;
            remaining -= chunkSize;
            currentOffset += chunkSize;
        }
        return totalWritten;
    }

    /**
     * READ BINARY - read data from currently selected EF.
     * @param offset starting offset within the file
     * @param length number of bytes to read
     * @return data read from the file
     * @throws CardException if APDU transmission fails
     */
    public byte[] readBinary(int offset, int length) throws CardException {
        if (length <= 0) {
            return new byte[0];
        }

        // Limit single read to 256 bytes per ISO 7816-4
        int maxChunk = APDUConstants.MAX_READ_BINARY_LEN;
        byte[] result = new byte[length];
        int totalRead = 0;
        int currentOffset = offset;

        while (totalRead < length) {
            int chunkSize = Math.min(length - totalRead, maxChunk);
            byte p1 = (byte)((currentOffset >> 8) & 0xFF);
            byte p2 = (byte)(currentOffset & 0xFF);

            CommandAPDU command = new CommandAPDU(
                    APDUConstants.CLA_ISO7816,
                    APDUConstants.INS_READ_BINARY,
                    p1, p2, chunkSize
            );
            ResponseAPDU response = channel.transmit(command);
            checkResponse(response, "READ BINARY at offset " + currentOffset);

            byte[] received = response.getData();
            int receivedLen = Math.min(received.length, chunkSize);
            System.arraycopy(received, 0, result, totalRead, receivedLen);
            totalRead += receivedLen;
            currentOffset += receivedLen;

            // If we received less than requested, file may have ended
            if (receivedLen < chunkSize) {
                break;
            }
        }
        // Trim to actual bytes read
        if (totalRead < length) {
            byte[] trimmed = new byte[totalRead];
            System.arraycopy(result, 0, trimmed, 0, totalRead);
            return trimmed;
        }
        return result;
    }

    /**
     * CREATE FILE - create an elementary file.
     * @param fid file identifier
     * @param size maximum file size in bytes
     * @throws CardException if APDU transmission fails
     */
    public void createEF(short fid, short size) throws CardException {
        // Template: 0x63 0x04 <size_hi> <size_lo> <fid_hi> <fid_lo>
        byte[] data = new byte[6];
        data[0] = APDUConstants.CREATE_FILE_TEMPLATE_TAG;
        data[1] = APDUConstants.CREATE_FILE_DATA_LENGTH;
        data[2] = (byte)((size >> 8) & 0xFF);
        data[3] = (byte)(size & 0xFF);
        data[4] = (byte)((fid >> 8) & 0xFF);
        data[5] = (byte)(fid & 0xFF);

        CommandAPDU command = new CommandAPDU(
                APDUConstants.CLA_ISO7816,
                APDUConstants.INS_CREATE_FILE,
                APDUConstants.CREATE_FILE_P1,
                APDUConstants.CREATE_FILE_P2,
                data
        );
        ResponseAPDU response = channel.transmit(command);
        checkResponse(response, "CREATE FILE FID=" + Integer.toHexString(fid));
    }

    /**
     * PUT DATA - write raw data (used for MRZ initialization).
     * @param p1 P1 parameter
     * @param p2 P2 parameter (e.g., MRZ_TAG = 0x62)
     * @param data data to write
     * @throws CardException if APDU transmission fails
     */
    public void putData(byte p1, byte p2, byte[] data) throws CardException {
        CommandAPDU command = new CommandAPDU(
                APDUConstants.CLA_ISO7816,
                APDUConstants.INS_PUT_DATA,
                p1, p2, data
        );
        ResponseAPDU response = channel.transmit(command);
        checkResponse(response, "PUT DATA");
    }

    /**
     * Check response status word and throw exception on error.
     * @param response APDU response
     * @param operation description of the operation
     * @throws CardException if status word indicates an error
     */
    private void checkResponse(ResponseAPDU response, String operation) throws CardException {
        int sw = (response.getSW1() << 8) | response.getSW2();
        if (sw != APDUConstants.SW_SUCCESS) {
            throw new CardException(operation + " failed: SW=" + Integer.toHexString(sw));
        }
    }

    /**
     * Check if a file exists by trying to select it.
     * @param fid file identifier
     * @return true if file exists, false otherwise
     * @throws CardException if unexpected error occurs
     */
    public boolean fileExists(short fid) throws CardException {
        try {
            selectEF(fid);
            return true;
        } catch (CardException e) {
            // Check if error is "file not found"
            if (e.getMessage() != null && e.getMessage().contains("6a82")) {
                return false;
            }
            throw e;
        }
    }

    /**
     * Ensure a file exists, create it if missing.
     * @param fid file identifier
     * @param size size to use when creating
     * @throws CardException if creation fails
     */
    public void ensureEFExists(short fid, short size) throws CardException {
        if (!fileExists(fid)) {
            createEF(fid, size);
        }
    }
}