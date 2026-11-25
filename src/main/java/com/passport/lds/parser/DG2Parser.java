package com.passport.lds.parser;

import com.passport.lds.model.DG2Info;
import org.jmrtd.lds.icao.DG2File;
import org.jmrtd.lds.iso19794.FaceImageInfo;
import org.jmrtd.lds.iso19794.FaceInfo;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * DG2 parser - extracts JPEG image from DG2 binary.
 */
public class DG2Parser {
    
    /**
     * Parse DG2 binary and extract JPEG image.
     * @param dg2Path path to DG2.bin file
     * @return DG2Info containing image data and metadata
     */
    public static DG2Info parse(String dg2Path) throws Exception {
        byte[] data = Files.readAllBytes(Paths.get(dg2Path));
        return parse(data);
    }
    
    /**
     * Parse DG2 binary data and extract JPEG image.
     * @param dg2Data DG2 binary data
     * @return DG2Info containing image data and metadata
     */
    public static DG2Info parse(byte[] dg2Data) throws Exception {
        try (InputStream in = new ByteArrayInputStream(dg2Data)) {
            DG2File dg2 = new DG2File(in);
            List<FaceInfo> faceInfos = dg2.getFaceInfos();
            if (faceInfos.isEmpty()) {
                throw new IOException("No FaceInfo found in DG2");
            }
            FaceInfo faceInfo = faceInfos.get(0);
            List<FaceImageInfo> faceImageInfos = faceInfo.getFaceImageInfos();
            if (faceImageInfos.isEmpty()) {
                throw new IOException("No FaceImageInfo found in FaceInfo");
            }
            FaceImageInfo faceImageInfo = faceImageInfos.get(0);
            
            // Extract image data
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (InputStream imageIn = faceImageInfo.getImageInputStream()) {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = imageIn.read(buffer)) != -1) {
                    baos.write(buffer, 0, len);
                }
            }
            
            DG2Info info = new DG2Info();
            info.setWidth(faceImageInfo.getWidth());
            info.setHeight(faceImageInfo.getHeight());
            info.setImageLength(faceImageInfo.getImageLength());
            info.setImageData(baos.toByteArray());
            
            return info;
        }
    }
    
    /**
     * Extract JPEG image from DG2 binary and save to file.
     * @param dg2Path path to DG2.bin file
     * @param outputJpgPath output path for JPEG file
     */
    public static void toJpg(String dg2Path, String outputJpgPath) throws Exception {
        DG2Info info = parse(dg2Path);
        Files.write(Paths.get(outputJpgPath), info.getImageData());
        System.out.println("Extracted JPEG to: " + outputJpgPath);
        System.out.println("Image size: " + info.getWidth() + "x" + info.getHeight() + ", " + info.getImageLength() + " bytes");
    }
}
