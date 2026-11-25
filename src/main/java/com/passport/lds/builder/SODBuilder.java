package com.passport.lds.builder;

import com.passport.lds.util.CertificateUtil;
import org.jmrtd.lds.SODFile;


import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * SOD builder - generates Security Object Document.
 */
public class SODBuilder {
    
    /**
     * Build SOD binary from DG data files.
     * @param dgFiles map of DG tag to file path (e.g., 0x0101 -> "release/dg1.bin")
     * @param privateKey private key for signing
     * @param certificate certificate for signature
     * @return SOD binary data
     */
    public static byte[] build(Map<Integer, String> dgFiles, PrivateKey privateKey, X509Certificate certificate) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        Map<Integer, byte[]> hashes = new HashMap<>();
        
        for (Map.Entry<Integer, String> entry : dgFiles.entrySet()) {
            byte[] data = Files.readAllBytes(Paths.get(entry.getValue()));
            byte[] hash = digest.digest(data);
            hashes.put(entry.getKey(), hash);
            System.out.println("Hashed DG" + Integer.toHexString(entry.getKey()) + ": " + data.length + " bytes");
        }
        
        SODFile sod = new SODFile("SHA256", "RSA", hashes, privateKey, certificate);
        return sod.getEncoded();
    }
    
    /**
     * Build SOD binary from DG data bytes.
     * @param dgData map of DG tag to data bytes
     * @param privateKey private key for signing
     * @param certificate certificate for signature
     * @return SOD binary data
     */
    public static byte[] buildFromData(Map<Integer, byte[]> dgData, PrivateKey privateKey, X509Certificate certificate) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        Map<Integer, byte[]> hashes = new HashMap<>();
        
        for (Map.Entry<Integer, byte[]> entry : dgData.entrySet()) {
            byte[] hash = digest.digest(entry.getValue());
            hashes.put(entry.getKey(), hash);
        }
        
        SODFile sod = new SODFile("SHA256", "RSA", hashes, privateKey, certificate);
        return sod.getEncoded();
    }
    
    /**
     * Build and save SOD binary to file (uses self-signed certificate).
     * @param dgFiles map of DG tag to file path
     * @param outputPath output file path
     */
    public static void buildToFile(Map<Integer, String> dgFiles, String outputPath) throws Exception {
        buildToFile(dgFiles, outputPath, null);
    }

    /**
     * Build and save SOD binary to file using the SOD key pair in {@code keysDir}.
     *
     * @param dgFiles    map of DG tag to file path
     * @param outputPath output file path
     * @param keysDir    project keys directory (contains sod_private.der / sod_cert.der);
     *                   null falls back to classpath resources / freshly generated key
     */
    public static void buildToFile(Map<Integer, String> dgFiles, String outputPath, java.nio.file.Path keysDir) throws Exception {
        CertificateUtil.KeyAndCertificate keyCert = CertificateUtil.getSelfSignedKeyAndCert(keysDir);
        byte[] sodData = build(dgFiles, keyCert.getPrivateKey(), keyCert.getCertificate());
        Files.write(Paths.get(outputPath), sodData);
        System.out.println("SOD saved to: " + outputPath);
        System.out.println("SOD size: " + sodData.length + " bytes");
    }
}
