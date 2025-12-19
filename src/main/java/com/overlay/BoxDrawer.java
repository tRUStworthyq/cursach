package com.overlay;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.List;

public class BoxDrawer {

    private Color boxColor = Color.RED;
    private double lineWidth = 2.0;
    private double fps = 0;

    public void drawBoxes(GraphicsContext gc, List<BoxSmoother.SmoothBox> boxes, float scaleX, float scaleY) {
        gc.setStroke(boxColor);
        gc.setLineWidth(lineWidth);
        gc.setFont(Font.font("Arial", 14));

        for (BoxSmoother.SmoothBox box : boxes) {
            double x = box.x1 * scaleX;
            double y = box.y1 * scaleY;
            double width = (box.x2 - box.x1) * scaleX;
            double height = (box.y2 - box.y1) * scaleY;

            gc.strokeRect(x, y, width, height);

            String label = String.format("C%d %.0f%%", box.classId, box.confidence * 100);
            gc.setFill(Color.BLACK);
            gc.fillRect(x, y - 18, label.length() * 8, 18);
            gc.setFill(boxColor);
            gc.fillText(label, x + 2, y - 4);
        }
        
        gc.setFill(Color.LIME);
        gc.setFont(Font.font("Arial", 16));
        gc.fillText(String.format("FPS: %.1f | Detections: %d", fps, boxes.size()), 10, 20);
    }

    public void setBoxColor(Color color) {
        this.boxColor = color;
    }

    public void setLineWidth(double width) {
        this.lineWidth = width;
    }
    
    public void setFps(double fps) {
        this.fps = fps;
    }
}
