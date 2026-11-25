package com.passport.lds.model;

import java.security.interfaces.RSAPublicKey;

/**
 * DG15 information model.
 * Contains Active Authentication public key.
 */
public class DG15Info {
    private RSAPublicKey publicKey;
    private byte[] encodedData;
    
    public DG15Info() {}
    
    public DG15Info(RSAPublicKey publicKey) {
        this.publicKey = publicKey;
    }
    
    public RSAPublicKey getPublicKey() { return publicKey; }
    public void setPublicKey(RSAPublicKey publicKey) { this.publicKey = publicKey; }
    public byte[] getEncodedData() { return encodedData; }
    public void setEncodedData(byte[] encodedData) { this.encodedData = encodedData; }
    
    @Override
    public String toString() {
        return "DG15Info{" +
                "modulusLength=" + (publicKey != null ? publicKey.getModulus().bitLength() : 0) +
                '}';
    }
}
