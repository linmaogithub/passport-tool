package com.passport.util;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.interfaces.RSAPrivateKey;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AaVerifierTest {

    @Test
    void verifiesAppletStyleIso9796Signature() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(1024);
        KeyPair keyPair = generator.generateKeyPair();

        byte[] challenge = new byte[] {1, 2, 3, 4, 5, 6, 7, 8};
        byte[] response = appletSignature((RSAPrivateKey) keyPair.getPrivate(), challenge);

        assertTrue(AaVerifier.verify(keyPair.getPublic(), challenge, response));

        byte[] otherChallenge = challenge.clone();
        otherChallenge[0] ^= 0x01;
        assertFalse(AaVerifier.verify(keyPair.getPublic(), otherChallenge, response));

        byte[] otherResponse = response.clone();
        otherResponse[0] ^= 0x01;
        assertFalse(AaVerifier.verify(keyPair.getPublic(), challenge, otherResponse));
    }

    /**
     * Reproduce the test applet's signature:
     * 0x6A || 106 zero bytes || SHA-1(M1 || challenge) || 0xBC, RSA raw-encrypted.
     */
    private static byte[] appletSignature(RSAPrivateKey key, byte[] challenge) throws Exception {
        byte[] m1 = new byte[106];
        byte[] message = new byte[m1.length + challenge.length];
        System.arraycopy(m1, 0, message, 0, m1.length);
        System.arraycopy(challenge, 0, message, m1.length, challenge.length);
        byte[] hash = MessageDigest.getInstance("SHA-1").digest(message);

        byte[] plain = new byte[128];
        plain[0] = 0x6A;
        System.arraycopy(m1, 0, plain, 1, m1.length);
        System.arraycopy(hash, 0, plain, 1 + m1.length, hash.length);
        plain[127] = (byte) 0xBC;

        BigInteger value = new BigInteger(1, plain);
        BigInteger encrypted = value.modPow(key.getPrivateExponent(), key.getModulus());
        byte[] raw = encrypted.toByteArray();
        byte[] response = new byte[128];
        int copyLength = Math.min(raw.length, response.length);
        System.arraycopy(raw, raw.length - copyLength, response,
                response.length - copyLength, copyLength);
        return response;
    }
}
