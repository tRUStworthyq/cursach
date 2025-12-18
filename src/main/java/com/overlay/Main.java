package com.overlay;

import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        WindowSelector selector = new WindowSelector();
        selector.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}



