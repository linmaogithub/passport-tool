package com.passport.lds.model;

/**
 * DG2 information model.
 * Contains metadata about the face image.
 */
public class DG2Info {
    private int width;
    private int height;
    private int imageLength;
    private byte[] imageData;
    
    public DG2Info() {}
    
    public DG2Info(int width, int height, int imageLength, byte[] imageData) {
        this.width = width;
        this.height = height;
        this.imageLength = imageLength;
        this.imageData = imageData;
    }
    
    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }
    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }
    public int getImageLength() { return imageLength; }
    public void setImageLength(int imageLength) { this.imageLength = imageLength; }
    public byte[] getImageData() { return imageData; }
    public void setImageData(byte[] imageData) { this.imageData = imageData; }
    
    @Override
    public String toString() {
        return "DG2Info{" +
                "width=" + width +
                ", height=" + height +
                ", imageLength=" + imageLength +
                '}';
    }
}
