package com.passport.lds.builder;
import com.passport.lds.model.DG12Info;
import com.passport.lds.util.TLVUtil;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
public class DG12Builder {
    public static byte[] build(DG12Info info) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] authBytes = info.getIssuingAuthority() != null ?
                info.getIssuingAuthority().getBytes(StandardCharsets.UTF_8) : new byte[0];
        byte[] subDir = TLVUtil.encodeTwoByteTag(0x5F1B, authBytes);
        byte[] dirChildren = new byte[2];
        dirChildren[0] = (byte)((0x5F1B >> 8) & 0xFF);
        dirChildren[1] = (byte)(0x5F1B & 0xFF);
        byte[] dir = TLVUtil.encodeDir(dirChildren);
        baos.write(dir);
        baos.write(subDir);
        byte[] value = baos.toByteArray();
        baos.reset();
        baos.write(0x6C);
        if (value.length < 128) {
            baos.write(value.length);
        } else {
            baos.write(0x80 | ((value.length >> 8) & 0xFF));
            baos.write(value.length & 0xFF);
        }
        baos.write(value, 0, value.length);
        return baos.toByteArray();
    }
}
