package com.overlay;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.FloatBuffer;

public class ImagePreprocessor {

    private int targetWidth;
    private int targetHeight;
    private FloatBuffer buffer;
    private BufferedImage resizedImage;
    private int[] pixels;

    public ImagePreprocessor(int targetWidth, int targetHeight) {
        this.targetWidth = targetWidth;
        this.targetHeight = targetHeight;
        this.buffer = FloatBuffer.allocate(3 * targetWidth * targetHeight);
        this.resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        this.pixels = new int[targetWidth * targetHeight];
    }

    public FloatBuffer preprocess(BufferedImage image) {
        Graphics2D g = resizedImage.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, targetWidth, targetHeight, null);
        g.dispose();
        
        resizedImage.getRGB(0, 0, targetWidth, targetHeight, pixels, 0, targetWidth);
        
        buffer.clear();
        
        int size = targetWidth * targetHeight;
        
        for (int i = 0; i < size; i++) {
            int rgb = pixels[i];
            buffer.put((rgb >> 16 & 0xFF) / 255.0f);
        }
        for (int i = 0; i < size; i++) {
            int rgb = pixels[i];
            buffer.put((rgb >> 8 & 0xFF) / 255.0f);
        }
        for (int i = 0; i < size; i++) {
            int rgb = pixels[i];
            buffer.put((rgb & 0xFF) / 255.0f);
        }
        
        buffer.rewind();
        return buffer;
    }

    public int getTargetWidth() {
        return targetWidth;
    }

    public int getTargetHeight() {
        return targetHeight;
    }
}
