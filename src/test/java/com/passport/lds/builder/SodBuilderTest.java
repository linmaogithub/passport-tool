package com.passport.lds.builder;

import com.passport.lds.util.CertificateUtil;
import org.jmrtd.lds.SODFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SodBuilderTest {

    @Test
    void buildsDeterministicSodWithMatchingHashes(@TempDir Path dir) throws Exception {
        CertificateUtil.KeyAndCertificate keyAndCert =
                CertificateUtil.generateAndSaveFixedKey(dir.toString());

        Map<Integer, byte[]> dgData = new HashMap<>();
        dgData.put(1, "dg1-content".getBytes(StandardCharsets.US_ASCII));
        dgData.put(2, "dg2-content".getBytes(StandardCharsets.US_ASCII));

        byte[] first = SODBuilder.buildFromData(dgData, keyAndCert.getPrivateKey(),
                keyAndCert.getCertificate());
        byte[] second = SODBuilder.buildFromData(dgData, keyAndCert.getPrivateKey(),
                keyAndCert.getCertificate());

        assertArrayEquals(first, second, "same key/cert/data must produce the same SOD");

        SODFile parsed = new SODFile(new ByteArrayInputStream(first));
        assertEquals("SHA-256", parsed.getDigestAlgorithm());
        assertEquals("RSA", parsed.getDigestEncryptionAlgorithm());

        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        assertArrayEquals(digest.digest(dgData.get(1)), parsed.getDataGroupHashes().get(1));
        assertArrayEquals(digest.digest(dgData.get(2)), parsed.getDataGroupHashes().get(2));
    }
}
