package com.passport.lds.builder;

import com.passport.lds.model.DG15Info;
import org.jmrtd.lds.icao.DG15File;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * DG15 builder - generates Active Authentication public key file.
 */
public class DG15Builder {
    
    /**
     * Generate a new RSA key pair and build DG15 binary.
     * @return DG15 binary data
     */
    public static byte[] generate() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        KeyPair keyPair = keyGen.generateKeyPair();
        
        DG15File dg15 = new DG15File((RSAPublicKey) keyPair.getPublic());
        return dg15.getEncoded();
    }
    
    /**
     * Build DG15 binary from existing public key.
     * @param publicKey RSA public key
     * @return DG15 binary data
     */
    public static byte[] build(RSAPublicKey publicKey) throws Exception {
        DG15File dg15 = new DG15File(publicKey);
        return dg15.getEncoded();
    }
    
    /**
     * Generate and save DG15 binary to file.
     * @param outputPath output file path
     * @return generated key pair (private key for AA)
     */
    public static KeyPair generateToFile(String outputPath) throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        KeyPair keyPair = keyGen.generateKeyPair();
        
        DG15File dg15 = new DG15File((RSAPublicKey) keyPair.getPublic());
        byte[] data = dg15.getEncoded();
        Files.write(Paths.get(outputPath), data);
        
        System.out.println("DG15 saved to: " + outputPath);
        System.out.println("Modulus length: " + ((RSAPublicKey) keyPair.getPublic()).getModulus().bitLength() + " bits");
        
        return keyPair;
    }
    
    /**
     * Generate key pair only (without saving DG15).
     * @return RSA key pair
     */
    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        return keyGen.generateKeyPair();
    }
}
