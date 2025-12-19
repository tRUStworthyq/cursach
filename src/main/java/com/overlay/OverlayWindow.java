package com.overlay;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.RECT;
import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.image.BufferedImage;
import java.nio.FloatBuffer;
import java.util.List;

public class OverlayWindow extends Stage {

    private WindowSelector.WindowInfo targetWindow;
    private WindowSelector selector;
    private Canvas canvas;
    private GraphicsContext gc;
    private ScreenCapture screenCapture;
    private ImagePreprocessor preprocessor;
    private OnnxModelWrapper model;
    private BoxDrawer boxDrawer;
    private BoxSmoother boxSmoother;
    private InputForwarder inputForwarder;
    private AnimationTimer timer;
    private boolean menuVisible = false;
    
    private int frameCount = 0;
    private double currentFps = 0;
    private long fpsUpdateTime = 0;
    
    private RECT cachedRect = new RECT();

    public OverlayWindow(WindowSelector.WindowInfo targetWindow, WindowSelector selector) {
        this.targetWindow = targetWindow;
        this.selector = selector;

        initStyle(StageStyle.TRANSPARENT);
        setAlwaysOnTop(true);

        canvas = new Canvas();
        Pane root = new Pane(canvas);
        root.setStyle("-fx-background-color: transparent;");

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        setScene(scene);

        screenCapture = new ScreenCapture();
        preprocessor = new ImagePreprocessor(640, 640);
        model = new OnnxModelWrapper("best_v17.onnx");
        boxDrawer = new BoxDrawer();
        boxSmoother = new BoxSmoother();
        inputForwarder = new InputForwarder(targetWindow.getHwnd());

        gc = canvas.getGraphicsContext2D();

        setupInputHandling(scene);
        startOverlayLoop();
    }

    private void setupInputHandling(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.TAB) {
                toggleMenu();
                event.consume();
            } else if (!menuVisible) {
                inputForwarder.forwardKeyPress(event);
            }
        });

        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode() != KeyCode.TAB && !menuVisible) {
                inputForwarder.forwardKeyRelease(event);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (!menuVisible) {
                inputForwarder.forwardMousePress(event);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (!menuVisible) {
                inputForwarder.forwardMouseRelease(event);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_MOVED, event -> {
            if (!menuVisible) {
                inputForwarder.forwardMouseMove(event);
            }
        });
    }

    private void toggleMenu() {
        menuVisible = !menuVisible;
        if (menuVisible) {
            selector.showSelector();
        } else {
            selector.hideSelector();
        }
    }

    private void startOverlayLoop() {
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                updateOverlay();
            }
        };
        timer.start();
    }

    private void updateOverlay() {
        HWND hwnd = targetWindow.getHwnd();
        
        if (!isTargetWindowActive(hwnd)) {
            gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
            return;
        }

        User32.INSTANCE.GetWindowRect(hwnd, cachedRect);
        int x = cachedRect.left;
        int y = cachedRect.top;
        int width = cachedRect.right - cachedRect.left;
        int height = cachedRect.bottom - cachedRect.top;

        setX(x);
        setY(y);
        canvas.setWidth(width);
        canvas.setHeight(height);
        setWidth(width);
        setHeight(height);

        long currentTime = System.currentTimeMillis();
        frameCount++;
        if (currentTime - fpsUpdateTime >= 1000) {
            currentFps = frameCount * 1000.0 / (currentTime - fpsUpdateTime);
            frameCount = 0;
            fpsUpdateTime = currentTime;
            boxDrawer.setFps(currentFps);
        }

        BufferedImage screenshot = screenCapture.captureWindow(hwnd);
        if (screenshot == null) {
            return;
        }

        FloatBuffer tensor = preprocessor.preprocess(screenshot);
        List<OnnxModelWrapper.Detection> detections = model.predict(tensor);
        List<BoxSmoother.SmoothBox> smoothedBoxes = boxSmoother.smooth(detections);

        gc.clearRect(0, 0, width, height);

        float scaleX = (float) width / preprocessor.getTargetWidth();
        float scaleY = (float) height / preprocessor.getTargetHeight();

        boxDrawer.drawBoxes(gc, smoothedBoxes, scaleX, scaleY);
    }

    private boolean isTargetWindowActive(HWND hwnd) {
        HWND foreground = User32.INSTANCE.GetForegroundWindow();
        return foreground != null && foreground.equals(hwnd);
    }

    @Override
    public void close() {
        if (timer != null) {
            timer.stop();
        }
        if (model != null) {
            model.close();
        }
        super.close();
    }
}
