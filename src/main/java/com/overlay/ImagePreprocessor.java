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
    private int[] resizedPixels;
    private Graphics2D graphics;

    public ImagePreprocessor(int targetWidth, int targetHeight) {
        this.targetWidth = targetWidth;
        this.targetHeight = targetHeight;
        int size = targetWidth * targetHeight;
        this.buffer = FloatBuffer.allocate(3 * size);
        this.resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        this.resizedPixels = ((DataBufferInt) resizedImage.getRaster().getDataBuffer()).getData();
        this.graphics = resizedImage.createGraphics();
        this.graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    public FloatBuffer preprocess(BufferedImage image) {
        graphics.drawImage(image, 0, 0, targetWidth, targetHeight, null);
        
        buffer.clear();
        
        int size = targetWidth * targetHeight;
        
        for (int i = 0; i < size; i++) {
            buffer.put((resizedPixels[i] >> 16 & 0xFF) / 255.0f);
        }
        for (int i = 0; i < size; i++) {
            buffer.put((resizedPixels[i] >> 8 & 0xFF) / 255.0f);
        }
        for (int i = 0; i < size; i++) {
            buffer.put((resizedPixels[i] & 0xFF) / 255.0f);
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
