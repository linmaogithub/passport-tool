package com.passport.lds.builder;

import net.coobird.thumbnailator.Thumbnails;
import org.jmrtd.lds.iso19794.FaceImageInfo;
import org.jmrtd.lds.iso19794.FaceInfo;
import org.jmrtd.lds.icao.DG2File;
import net.sf.scuba.data.Gender;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;

/**
 * DG2 builder - converts JPEG image to DG2 binary format.
 */
public class DG2Builder {
    
    /**
     * Build DG2 binary from JPEG file with quality compression.
     * @param jpgPath path to input JPEG file
     * @param quality compression quality (0.0 - 1.0, where 1.0 = best quality, 0.25 = 25%)
     * @return DG2 binary data
     */
    public static byte[] fromJpg(String jpgPath, double quality) throws Exception {
        // Read original image
        byte[] originalData = Files.readAllBytes(Paths.get(jpgPath));
        BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(originalData));
        
        byte[] jpegData;
        if (quality < 1.0) {
            // Compress image
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Thumbnails.of(originalImage)
                    .scale(1)
                    .outputQuality(quality)
                    .outputFormat("jpg")
                    .toOutputStream(baos);
            jpegData = baos.toByteArray();
            System.out.println("Compressed: " + originalData.length + " -> " + jpegData.length + " bytes (quality=" + quality + ")");
        } else {
            jpegData = originalData;
        }
        
        // Get dimensions
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(jpegData));
        int width = image.getWidth();
        int height = image.getHeight();
        
        // Create FaceImageInfo
        FaceImageInfo faceImageInfo = new FaceImageInfo(
                Gender.UNSPECIFIED,
                FaceImageInfo.EyeColor.UNSPECIFIED,
                0,
                FaceImageInfo.HAIR_COLOR_UNSPECIFIED,
                FaceImageInfo.EXPRESSION_UNSPECIFIED,
                new int[]{0, 0, 0},
                new int[]{0, 0, 0},
                FaceImageInfo.FACE_IMAGE_TYPE_BASIC,
                FaceImageInfo.IMAGE_COLOR_SPACE_UNSPECIFIED,
                FaceImageInfo.SOURCE_TYPE_UNSPECIFIED,
                0, 0,
                new FaceImageInfo.FeaturePoint[0],
                width, height,
                new ByteArrayInputStream(jpegData),
                jpegData.length,
                FaceImageInfo.IMAGE_DATA_TYPE_JPEG
        );
        
        FaceInfo faceInfo = new FaceInfo(Collections.singletonList(faceImageInfo));
        DG2File dg2File = new DG2File(Collections.singletonList(faceInfo));
        
        return dg2File.getEncoded();
    }
    
    /**
     * Build DG2 binary from JPEG file (default quality 1.0).
     */
    public static byte[] fromJpg(String jpgPath) throws Exception {
        return fromJpg(jpgPath, 1.0);
    }
    
    /**
     * Build DG2 binary and save to file.
     */
    public static void fromJpgToFile(String jpgPath, String outputPath, double quality) throws Exception {
        byte[] dg2Data = fromJpg(jpgPath, quality);
        Files.write(Paths.get(outputPath), dg2Data);
        System.out.println("DG2 saved to: " + outputPath);
    }
    
    /**
     * Build DG2 binary and save to file (default quality 1.0).
     */
    public static void fromJpgToFile(String jpgPath, String outputPath) throws Exception {
        fromJpgToFile(jpgPath, outputPath, 1.0);
    }
}
