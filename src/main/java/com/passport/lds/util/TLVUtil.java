package com.passport.lds.util;
import java.io.ByteArrayOutputStream;
public class TLVUtil {
    public static byte[] encode(byte tag, byte[] value) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        baos.write(tag);
        if (value.length < 128) {
            baos.write(value.length);
        } else {
            baos.write(0x80 | ((value.length >> 8) & 0xFF));
            baos.write(value.length & 0xFF);
        }
        baos.write(value, 0, value.length);
        return baos.toByteArray();
    }
    public static byte[] encodeTwoByteTag(int tag, byte[] value) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        baos.write((tag >> 8) & 0xFF);
        baos.write(tag & 0xFF);
        if (value.length < 128) {
            baos.write(value.length);
        } else {
            baos.write(0x80 | ((value.length >> 8) & 0xFF));
            baos.write(value.length & 0xFF);
        }
        baos.write(value, 0, value.length);
        return baos.toByteArray();
    }
    public static byte[] encodeDir(byte[] childTags) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        baos.write(0x5C);
        baos.write(childTags.length);
        baos.write(childTags, 0, childTags.length);
        return baos.toByteArray();
    }
    public static int readTag(byte[] data, int offset) {
        int tag = data[offset] & 0xFF;
        if ((tag & 0x1F) == 0x1F) {
            tag = (tag << 8) | (data[offset + 1] & 0xFF);
            return tag;
        }
        return tag;
    }
    public static int readLength(byte[] data, int offset) {
        int len = data[offset] & 0xFF;
        if ((len & 0x80) != 0) {
            int bytes = len & 0x7F;
            len = 0;
            for (int i = 0; i < bytes; i++) {
                len = (len << 8) | (data[offset + 1 + i] & 0xFF);
            }
        }
        return len;
    }
    public static int skipTLV(byte[] data, int offset) {
        int tagLen = (readTag(data, offset) > 0xFF) ? 2 : 1;
        int len = readLength(data, offset + tagLen);
        int lenBytes = (data[offset + tagLen] & 0x80) != 0 ? (data[offset + tagLen] & 0x7F) + 1 : 1;
        return tagLen + lenBytes + len;
    }
}
