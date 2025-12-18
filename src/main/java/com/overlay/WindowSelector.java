package com.overlay;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinUser;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

public class WindowSelector extends Stage {

    private ListView<WindowInfo> windowList;
    private OverlayWindow overlayWindow;

    public WindowSelector() {
        setTitle("Window Selector");

        VBox root = new VBox(10);
        root.setPadding(new Insets(15));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #2b2b2b;");

        windowList = new ListView<>();
        windowList.setPrefHeight(300);
        windowList.setPrefWidth(400);
        windowList.setStyle("-fx-background-color: #3c3c3c; -fx-text-fill: white;");

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setStyle("-fx-background-color: #4a4a4a; -fx-text-fill: white;");
        refreshBtn.setOnAction(e -> refreshWindowList());

        Button selectBtn = new Button("Select Window");
        selectBtn.setStyle("-fx-background-color: #5a5a5a; -fx-text-fill: white;");
        selectBtn.setOnAction(e -> selectWindow());

        root.getChildren().addAll(windowList, refreshBtn, selectBtn);

        Scene scene = new Scene(root, 450, 400);
        setScene(scene);

        refreshWindowList();
    }

    private void refreshWindowList() {
        List<WindowInfo> windows = getOpenWindows();
        ObservableList<WindowInfo> items = FXCollections.observableArrayList(windows);
        windowList.setItems(items);
    }

    private List<WindowInfo> getOpenWindows() {
        List<WindowInfo> windows = new ArrayList<>();
        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            char[] windowText = new char[512];
            User32.INSTANCE.GetWindowText(hwnd, windowText, 512);
            String title = Native.toString(windowText).trim();

            if (!title.isEmpty() && User32.INSTANCE.IsWindowVisible(hwnd)) {
                windows.add(new WindowInfo(hwnd, title));
            }
            return true;
        }, null);
        return windows;
    }

    private void selectWindow() {
        WindowInfo selected = windowList.getSelectionModel().getSelectedItem();
        if (selected != null) {
            this.hide();
            if (overlayWindow != null) {
                overlayWindow.close();
            }
            overlayWindow = new OverlayWindow(selected, this);
            overlayWindow.show();
        }
    }

    public void showSelector() {
        this.show();
        if (overlayWindow != null) {
            overlayWindow.hide();
        }
    }

    public void hideSelector() {
        this.hide();
        if (overlayWindow != null) {
            overlayWindow.show();
        }
    }

    public static class WindowInfo {
        private HWND hwnd;
        private String title;

        public WindowInfo(HWND hwnd, String title) {
            this.hwnd = hwnd;
            this.title = title;
        }

        public HWND getHwnd() {
            return hwnd;
        }

        public String getTitle() {
            return title;
        }

        @Override
        public String toString() {
            return title;
        }
    }
}



