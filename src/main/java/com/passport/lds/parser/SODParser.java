package com.passport.lds.parser;

import com.passport.lds.model.SODInfo;
import org.jmrtd.lds.SODFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Map;

/**
 * SOD parser - extracts signature, hash information, and certificate from SOD binary.
 */
public class SODParser {

    public static SODInfo parse(String sodPath) throws Exception {
        byte[] data = Files.readAllBytes(Paths.get(sodPath));
        return parse(data);
    }

    public static SODInfo parse(byte[] sodData) throws Exception {
        try (InputStream in = new ByteArrayInputStream(sodData)) {
            SODFile sod = new SODFile(in);
            SODInfo info = new SODInfo();

            info.setDigestAlgorithm(sod.getDigestAlgorithm());
            info.setSignatureAlgorithm(sod.getDigestEncryptionAlgorithm());
            info.setHashes(sod.getDataGroupHashes());
            info.setEncodedData(sodData);

            // 正确的方法名：getDocSigningCertificate()
            try {
                X509Certificate cert = sod.getDocSigningCertificate();
                if (cert != null) {
                    info.setCertificate(cert);
                }
            } catch (Exception e) {
                // 如果单个证书获取失败，尝试获取证书列表
                try {
                    List<X509Certificate> certs = sod.getDocSigningCertificates();
                    if (certs != null && !certs.isEmpty()) {
                        info.setCertificate(certs.get(0));
                    }
                } catch (Exception e2) {
                    System.err.println("Warning: Could not extract certificate: " + e2.getMessage());
                }
            }

            return info;
        }
    }
}