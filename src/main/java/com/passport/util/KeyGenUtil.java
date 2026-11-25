package com.passport.util;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.jmrtd.lds.icao.DG15File;

/**
 * Key pair generation utility for AA (Active Authentication).
 */
public class KeyGenUtil {

    /**
     * Generate RSA key pair (2048 bits).
     */
    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(1024);
        return keyGen.generateKeyPair();
    }

    /**
     * Save private key to file (PKCS#8 DER format).
     */
    public static void savePrivateKey(PrivateKey privateKey, String filePath) throws Exception {
        byte[] encoded = privateKey.getEncoded();
        Files.write(Paths.get(filePath), encoded);
    }

    /**
     * Save public key to file (X.509 DER format).
     */
    public static void savePublicKey(PublicKey publicKey, String filePath) throws Exception {
        byte[] encoded = publicKey.getEncoded();
        Files.write(Paths.get(filePath), encoded);
    }

    /**
     * Load private key from file (PKCS#8 DER format).
     */
    public static PrivateKey loadPrivateKey(String filePath) throws Exception {
        byte[] keyBytes = Files.readAllBytes(Paths.get(filePath));
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePrivate(spec);
    }

    /**
     * Load public key from file (X.509 DER format).
     */
    public static PublicKey loadPublicKey(String filePath) throws Exception {
        byte[] keyBytes = Files.readAllBytes(Paths.get(filePath));
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePublic(spec);
    }

    /**
     * Generate DG15 binary from public key.
     */
    public static byte[] generateDG15(PublicKey publicKey) throws Exception {
        if (!(publicKey instanceof RSAPublicKey)) {
            throw new IllegalArgumentException("Public key must be RSA");
        }
        DG15File dg15 = new DG15File((RSAPublicKey) publicKey);
        return dg15.getEncoded();
    }

    /**
     * Generate everything: key pair + DG15
     * @param outputDir output directory
     * @return the generated key pair
     */
    public static KeyPair generateAll1(String outputDir) throws Exception {
        Path dir = Paths.get(outputDir);
        Files.createDirectories(dir);
        
        KeyPair keyPair = generateKeyPair();
        
        String privPath = dir.resolve("aa_private.der").toString();
        String pubPath = dir.resolve("aa_public.der").toString();
        String dg15Path = dir.resolve("dg15.bin").toString();
        
        savePrivateKey(keyPair.getPrivate(), privPath);
        savePublicKey(keyPair.getPublic(), pubPath);
        
        byte[] dg15Data = generateDG15(keyPair.getPublic());
        Files.write(Paths.get(dg15Path), dg15Data);
        
        System.out.println("Generated AA key pair:");
        System.out.println("  Private key: " + privPath);
        System.out.println("  Public key:  " + pubPath);
        System.out.println("  DG15 file:   " + dg15Path);
        System.out.println();
        System.out.println("RSA modulus length: " + ((RSAPublicKey) keyPair.getPublic()).getModulus().bitLength() + " bits");
        
        return keyPair;
    }
    public static KeyPair generateAll(String outputDir) throws Exception {
        Path dir = Paths.get(outputDir);
        Files.createDirectories(dir);

        KeyPair keyPair = generateKeyPair();

        String privPath = dir.resolve("aa_private.der").toString();
        String pubPath = dir.resolve("aa_public.der").toString();
        String dg15Path = dir.resolve("dg15.bin").toString();

        savePrivateKey(keyPair.getPrivate(), privPath);
        savePublicKey(keyPair.getPublic(), pubPath);

        byte[] dg15Data = generateDG15(keyPair.getPublic());
        Files.write(Paths.get(dg15Path), dg15Data);

        System.out.println("Generated AA key pair:");
        System.out.println("  Private key: " + privPath);
        System.out.println("  Public key:  " + pubPath);
        System.out.println("  DG15 file:   " + dg15Path);
        System.out.println();
        System.out.println("RSA modulus length: " + ((RSAPublicKey) keyPair.getPublic()).getModulus().bitLength() + " bits");

        return keyPair;
    }
	    /**
     * Load private key from bytes (PKCS#8 DER format).
     */
    public static PrivateKey loadPrivateKeyFromBytes(byte[] keyBytes) throws Exception {
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePrivate(spec);
    }

    /**
     * Load public key from bytes (X.509 DER format).
     */
    public static PublicKey loadPublicKeyFromBytes(byte[] keyBytes) throws Exception {
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePublic(spec);
    }
}
