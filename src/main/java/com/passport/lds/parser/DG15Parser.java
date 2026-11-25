package com.passport.lds.parser;

import com.passport.lds.model.DG15Info;
import org.jmrtd.lds.icao.DG15File;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.interfaces.RSAPublicKey;

/**
 * DG15 parser - extracts public key from DG15 binary.
 */
public class DG15Parser {
    
    public static DG15Info parse(String dg15Path) throws Exception {
        byte[] data = Files.readAllBytes(Paths.get(dg15Path));
        return parse(data);
    }
    
    public static DG15Info parse(byte[] dg15Data) throws Exception {
        try (InputStream in = new ByteArrayInputStream(dg15Data)) {
            DG15File dg15 = new DG15File(in);
            DG15Info info = new DG15Info();
            info.setPublicKey((RSAPublicKey) dg15.getPublicKey());
            info.setEncodedData(dg15Data);
            return info;
        }
    }
}
