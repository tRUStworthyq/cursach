package com.overlay;

import java.util.ArrayList;
import java.util.List;

public class BoxSmoother {

    private List<SmoothBox> trackedBoxes = new ArrayList<>();
    private float smoothFactor = 0.3f;
    private int maxMissedFrames = 5;
    private float iouThreshold = 0.3f;

    public List<SmoothBox> smooth(List<OnnxModelWrapper.Detection> detections) {
        for (SmoothBox box : trackedBoxes) {
            box.matched = false;
        }

        for (OnnxModelWrapper.Detection det : detections) {
            SmoothBox best = null;
            float bestIou = iouThreshold;

            for (SmoothBox box : trackedBoxes) {
                if (!box.matched && box.classId == det.classId) {
                    float iou = calculateIou(det, box);
                    if (iou > bestIou) {
                        bestIou = iou;
                        best = box;
                    }
                }
            }

            if (best != null) {
                best.update(det, smoothFactor);
                best.matched = true;
                best.missedFrames = 0;
            } else {
                SmoothBox newBox = new SmoothBox(det);
                newBox.matched = true;
                trackedBoxes.add(newBox);
            }
        }

        List<SmoothBox> toRemove = new ArrayList<>();
        for (SmoothBox box : trackedBoxes) {
            if (!box.matched) {
                box.missedFrames++;
                if (box.missedFrames > maxMissedFrames) {
                    toRemove.add(box);
                }
            }
        }
        trackedBoxes.removeAll(toRemove);

        List<SmoothBox> result = new ArrayList<>();
        for (SmoothBox box : trackedBoxes) {
            if (box.missedFrames <= 2) {
                result.add(box);
            }
        }

        return result;
    }

    private float calculateIou(OnnxModelWrapper.Detection det, SmoothBox box) {
        float x1 = Math.max(det.x1, box.x1);
        float y1 = Math.max(det.y1, box.y1);
        float x2 = Math.min(det.x2, box.x2);
        float y2 = Math.min(det.y2, box.y2);

        float intersection = Math.max(0, x2 - x1) * Math.max(0, y2 - y1);
        float areaA = (det.x2 - det.x1) * (det.y2 - det.y1);
        float areaB = (box.x2 - box.x1) * (box.y2 - box.y1);
        float union = areaA + areaB - intersection;

        return union > 0 ? intersection / union : 0;
    }

    public void setSmoothFactor(float factor) {
        this.smoothFactor = factor;
    }

    public static class SmoothBox {
        public float x1, y1, x2, y2;
        public float confidence;
        public int classId;
        public int missedFrames = 0;
        public boolean matched = false;

        public SmoothBox(OnnxModelWrapper.Detection det) {
            this.x1 = det.x1;
            this.y1 = det.y1;
            this.x2 = det.x2;
            this.y2 = det.y2;
            this.confidence = det.confidence;
            this.classId = det.classId;
        }

        public void update(OnnxModelWrapper.Detection det, float smooth) {
            this.x1 = lerp(this.x1, det.x1, smooth);
            this.y1 = lerp(this.y1, det.y1, smooth);
            this.x2 = lerp(this.x2, det.x2, smooth);
            this.y2 = lerp(this.y2, det.y2, smooth);
            this.confidence = det.confidence;
        }

        private float lerp(float a, float b, float t) {
            return a + (b - a) * t;
        }
    }
}

