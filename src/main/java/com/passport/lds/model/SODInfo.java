package com.passport.lds.model;

import java.security.cert.X509Certificate;
import java.util.Map;

/**
 * SOD information model.
 * Contains signatures and hashes of all DGs.
 */
public class SODInfo {
    private String digestAlgorithm;
    private String signatureAlgorithm;
    private Map<Integer, byte[]> hashes;
    private byte[] signature;
    private X509Certificate certificate;
    private byte[] encodedData;
    
    public SODInfo() {}
    
    public String getDigestAlgorithm() { return digestAlgorithm; }
    public void setDigestAlgorithm(String digestAlgorithm) { this.digestAlgorithm = digestAlgorithm; }
    public String getSignatureAlgorithm() { return signatureAlgorithm; }
    public void setSignatureAlgorithm(String signatureAlgorithm) { this.signatureAlgorithm = signatureAlgorithm; }
    public Map<Integer, byte[]> getHashes() { return hashes; }
    public void setHashes(Map<Integer, byte[]> hashes) { this.hashes = hashes; }
    public byte[] getSignature() { return signature; }
    public void setSignature(byte[] signature) { this.signature = signature; }
    public X509Certificate getCertificate() { return certificate; }
    public void setCertificate(X509Certificate certificate) { this.certificate = certificate; }
    public byte[] getEncodedData() { return encodedData; }
    public void setEncodedData(byte[] encodedData) { this.encodedData = encodedData; }
    
    @Override
    public String toString() {
        return "SODInfo{" +
                "digestAlgorithm='" + digestAlgorithm + '\'' +
                ", signatureAlgorithm='" + signatureAlgorithm + '\'' +
                ", hashCount=" + (hashes != null ? hashes.size() : 0) +
                '}';
    }
}
