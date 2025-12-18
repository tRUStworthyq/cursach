package com.overlay;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.OrtSession.Result;
import ai.onnxruntime.OrtProvider;

import java.io.File;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class OnnxModelWrapper {

    private OrtEnvironment env;
    private OrtSession session;
    private String inputName;
    private float confidenceThreshold = 0.25f;
    private float nmsThreshold = 0.45f;
    private boolean loaded = false;
    
    private long totalInferenceTime = 0;
    private int inferenceCount = 0;
    
    private long[] inputShape = {1, 3, 640, 640};
    private FloatBuffer inputBuffer;
    private OnnxTensor reusableTensor;

    public OnnxModelWrapper(String modelPath) {
        try {
            env = OrtEnvironment.getEnvironment();
            
            File modelFile = new File(modelPath);
            if (!modelFile.exists()) {
                String jarDir = new File(OnnxModelWrapper.class.getProtectionDomain()
                        .getCodeSource().getLocation().toURI()).getParent();
                modelFile = new File(jarDir, modelPath);
            }
            if (!modelFile.exists()) {
                modelFile = new File("F:/app/best_v17.onnx");
            }
            if (!modelFile.exists()) {
                modelFile = new File("F:/app/best.onnx");
            }
            
            System.out.println("Loading model from: " + modelFile.getAbsolutePath());
            
            OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            
            try {
                opts.addCUDA(0);
                System.out.println("CUDA GPU acceleration enabled (RTX 2060)");
            } catch (Exception e) {
                System.out.println("CUDA not available, using CPU: " + e.getMessage());
            }
            
            session = env.createSession(modelFile.getAbsolutePath(), opts);
            inputName = session.getInputNames().iterator().next();
            
            int bufferSize = (int)(inputShape[0] * inputShape[1] * inputShape[2] * inputShape[3]);
            inputBuffer = FloatBuffer.allocate(bufferSize);
            
            loaded = true;
            System.out.println("Model loaded successfully, input name: " + inputName);
        } catch (Exception e) {
            System.err.println("Failed to load model: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public boolean isLoaded() {
        return loaded;
    }

    public List<Detection> predict(FloatBuffer buffer) {
        List<Detection> detections = new ArrayList<>();

        if (!loaded || session == null) {
            return detections;
        }

        try {
            long startTime = System.nanoTime();
            
            OnnxTensor tensor = OnnxTensor.createTensor(env, buffer, inputShape);
            Result result = session.run(Collections.singletonMap(inputName, tensor));
            
            Object outputObj = result.get(0).getValue();

            if (outputObj instanceof float[][][]) {
                float[][][] output = (float[][][]) outputObj;
                
                int numDetections = output[0][0].length;
                int numFeatures = output[0].length;
                
                for (int i = 0; i < numDetections; i++) {
                    float x = output[0][0][i];
                    float y = output[0][1][i];
                    float w = output[0][2][i];
                    float h = output[0][3][i];
                    
                    float maxConf = 0;
                    int classId = 0;
                    for (int c = 4; c < numFeatures; c++) {
                        if (output[0][c][i] > maxConf) {
                            maxConf = output[0][c][i];
                            classId = c - 4;
                        }
                    }
                    
                    if (maxConf >= confidenceThreshold) {
                        float x1 = x - w / 2;
                        float y1 = y - h / 2;
                        float x2 = x + w / 2;
                        float y2 = y + h / 2;
                        detections.add(new Detection(x1, y1, x2, y2, maxConf, classId));
                    }
                }
            } else if (outputObj instanceof float[][]) {
                float[][] output = (float[][]) outputObj;
                
                int numFeatures = output.length;
                int numDetections = output[0].length;
                
                for (int i = 0; i < numDetections; i++) {
                    float x = output[0][i];
                    float y = output[1][i];
                    float w = output[2][i];
                    float h = output[3][i];
                    
                    float maxConf = 0;
                    int classId = 0;
                    for (int c = 4; c < numFeatures; c++) {
                        if (output[c][i] > maxConf) {
                            maxConf = output[c][i];
                            classId = c - 4;
                        }
                    }
                    
                    if (maxConf >= confidenceThreshold) {
                        float x1 = x - w / 2;
                        float y1 = y - h / 2;
                        float x2 = x + w / 2;
                        float y2 = y + h / 2;
                        detections.add(new Detection(x1, y1, x2, y2, maxConf, classId));
                    }
                }
            }

            tensor.close();
            result.close();
            
            detections = applyNMS(detections);
            
            long endTime = System.nanoTime();
            long inferenceTime = (endTime - startTime) / 1_000_000;
            totalInferenceTime += inferenceTime;
            inferenceCount++;
            
            if (inferenceCount % 30 == 0) {
                double avgTime = (double) totalInferenceTime / inferenceCount;
                double fps = 1000.0 / avgTime;
                System.out.println(String.format("Inference: %dms, Avg: %.1fms, FPS: %.1f, Detections: %d", 
                    inferenceTime, avgTime, fps, detections.size()));
                
                for (Detection d : detections) {
                    System.out.println(String.format("  -> Class %d, Conf: %.2f, Box: [%.0f, %.0f, %.0f, %.0f]",
                        d.classId, d.confidence, d.x1, d.y1, d.x2, d.y2));
                }
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }

        return detections;
    }
    
    private List<Detection> applyNMS(List<Detection> detections) {
        if (detections.isEmpty()) {
            return detections;
        }
        
        detections.sort(Comparator.comparingDouble(d -> -d.confidence));
        
        List<Detection> result = new ArrayList<>();
        boolean[] suppressed = new boolean[detections.size()];
        
        for (int i = 0; i < detections.size(); i++) {
            if (suppressed[i]) continue;
            
            Detection det = detections.get(i);
            result.add(det);
            
            for (int j = i + 1; j < detections.size(); j++) {
                if (suppressed[j]) continue;
                
                Detection other = detections.get(j);
                if (det.classId == other.classId && iou(det, other) > nmsThreshold) {
                    suppressed[j] = true;
                }
            }
        }
        
        return result;
    }
    
    private float iou(Detection a, Detection b) {
        float x1 = Math.max(a.x1, b.x1);
        float y1 = Math.max(a.y1, b.y1);
        float x2 = Math.min(a.x2, b.x2);
        float y2 = Math.min(a.y2, b.y2);
        
        float intersection = Math.max(0, x2 - x1) * Math.max(0, y2 - y1);
        float areaA = (a.x2 - a.x1) * (a.y2 - a.y1);
        float areaB = (b.x2 - b.x1) * (b.y2 - b.y1);
        float union = areaA + areaB - intersection;
        
        return union > 0 ? intersection / union : 0;
    }

    public void setConfidenceThreshold(float threshold) {
        this.confidenceThreshold = threshold;
    }
    
    public void setNmsThreshold(float threshold) {
        this.nmsThreshold = threshold;
    }

    public void close() {
        try {
            if (session != null) session.close();
            if (env != null) env.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class Detection {
        public float x1, y1, x2, y2, confidence;
        public int classId;

        public Detection(float x1, float y1, float x2, float y2, float confidence, int classId) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.confidence = confidence;
            this.classId = classId;
        }
    }
}
