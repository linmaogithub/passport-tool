package com.passport.util;

import org.jmrtd.Util;

import javax.crypto.Cipher;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.util.Arrays;

/**
 * Verifies the Active Authentication (INTERNAL AUTHENTICATE) response produced by
 * the JMRTD test applet.
 *
 * <p>The applet builds an ISO 9796-2 signature over:</p>
 * <pre>
 *   0x6A || M1 (106 zero bytes) || SHA-1(M1 || challenge) (20 bytes) || 0xBC
 * </pre>
 * and encrypts the 128-byte block with its RSA private key. Verification therefore
 * needs a raw RSA public operation (no PKCS#1 padding) followed by ISO 9796-2
 * message recovery — not {@code MD5withRSA} or {@code SHA1withRSA}.
 *
 * <p>This class is deliberately independent of the card connection so it can be
 * tested with an offline vector.</p>
 */
public final class AaVerifier {

    private static final int APPLET_BLOCK_SIZE = 128;
    private static final int DIGEST_LENGTH = 20;
    private static final int TRAILER_LENGTH = 1;

    private AaVerifier() {
    }

    /**
     * Verify an AA response.
     *
     * @param publicKey AA public key from DG15
     * @param challenge the 8-byte challenge sent to the card
     * @param response  the 128-byte INTERNAL AUTHENTICATE response
     * @return true when the ISO 9796-2 signature and embedded SHA-1 digest are valid
     */
    public static boolean verify(PublicKey publicKey, byte[] challenge, byte[] response) {
        if (publicKey == null || challenge == null || challenge.length != 8
                || response == null || response.length != APPLET_BLOCK_SIZE) {
            return false;
        }

        try {
            Cipher cipher = Cipher.getInstance("RSA/ECB/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, publicKey);
            byte[] plain = cipher.doFinal(response);
            if (plain.length != APPLET_BLOCK_SIZE) {
                return false;
            }

            // recoverMessage validates the ISO 9796-2 header/trailer and returns M1.
            byte[] m1 = Util.recoverMessage(DIGEST_LENGTH, plain);
            int hashOffset = plain.length - TRAILER_LENGTH - DIGEST_LENGTH;
            if (hashOffset < 0) {
                return false;
            }

            byte[] expected = MessageDigest.getInstance("SHA-1")
                    .digest(concat(m1, challenge));
            byte[] actual = Arrays.copyOfRange(plain, hashOffset, hashOffset + DIGEST_LENGTH);
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}
