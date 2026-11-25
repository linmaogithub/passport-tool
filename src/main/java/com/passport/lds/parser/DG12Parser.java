package com.passport.lds.parser;
import com.passport.lds.model.DG12Info;
import com.passport.lds.util.TLVUtil;
import java.nio.charset.StandardCharsets;
public class DG12Parser {
    public static DG12Info parse(byte[] data) throws Exception {
        DG12Info info = new DG12Info();
        int offset = 0;
        if ((data[offset] & 0xFF) != 0x6C) {
            throw new Exception("Invalid DG12 tag: " + Integer.toHexString(data[offset] & 0xFF));
        }
        offset++;
        int outerLen = TLVUtil.readLength(data, offset);
        int lenBytes = (data[offset] & 0x80) != 0 ? (data[offset] & 0x7F) + 1 : 1;
        offset += lenBytes;
        if ((data[offset] & 0xFF) != 0x5C) {
            throw new Exception("Expected directory tag 0x5C");
        }
        offset++;
        int dirLen = TLVUtil.readLength(data, offset);
        lenBytes = (data[offset] & 0x80) != 0 ? (data[offset] & 0x7F) + 1 : 1;
        offset += lenBytes;
        offset += dirLen;
        int tag = TLVUtil.readTag(data, offset);
        if (tag != 0x5F1B) {
            throw new Exception("Expected tag 0x5F1B, got " + Integer.toHexString(tag));
        }
        int tagLen = (tag > 0xFF) ? 2 : 1;
        offset += tagLen;
        int len = TLVUtil.readLength(data, offset);
        int valueLen = len;
        lenBytes = (data[offset] & 0x80) != 0 ? (data[offset] & 0x7F) + 1 : 1;
        offset += lenBytes;
        if (valueLen > 0) {
            byte[] authBytes = new byte[valueLen];
            System.arraycopy(data, offset, authBytes, 0, valueLen);
            info.setIssuingAuthority(new String(authBytes, StandardCharsets.UTF_8));
        }
        return info;
    }
}
