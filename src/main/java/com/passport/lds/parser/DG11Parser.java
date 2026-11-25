package com.passport.lds.parser;
import com.passport.lds.model.DG11Info;
import com.passport.lds.util.TLVUtil;
import java.nio.charset.StandardCharsets;
public class DG11Parser {
    public static DG11Info parse(byte[] data) throws Exception {
        DG11Info info = new DG11Info();
        int offset = 0;
        if ((data[offset] & 0xFF) != 0x6B) {
            throw new Exception("Invalid DG11 tag: " + Integer.toHexString(data[offset] & 0xFF));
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
        if (tag != 0x5F0E) {
            throw new Exception("Expected tag 0x5F0E, got " + Integer.toHexString(tag));
        }
        int tagLen = (tag > 0xFF) ? 2 : 1;
        offset += tagLen;
        int len = TLVUtil.readLength(data, offset);
        int valueLen = len;
        lenBytes = (data[offset] & 0x80) != 0 ? (data[offset] & 0x7F) + 1 : 1;
        offset += lenBytes;
        byte[] nameBytes = new byte[valueLen];
        System.arraycopy(data, offset, nameBytes, 0, valueLen);
        info.setChineseName(new String(nameBytes, StandardCharsets.UTF_8));
        offset += valueLen;
        tag = TLVUtil.readTag(data, offset);
        if (tag != 0x5F0F) {
            throw new Exception("Expected tag 0x5F0F, got " + Integer.toHexString(tag));
        }
        tagLen = (tag > 0xFF) ? 2 : 1;
        offset += tagLen;
        len = TLVUtil.readLength(data, offset);
        valueLen = len;
        lenBytes = (data[offset] & 0x80) != 0 ? (data[offset] & 0x7F) + 1 : 1;
        offset += lenBytes;
        byte[] pinyinBytes = new byte[valueLen];
        System.arraycopy(data, offset, pinyinBytes, 0, valueLen);
        info.setPinyinName(new String(pinyinBytes, StandardCharsets.US_ASCII));
        return info;
    }
}
