package com.nova.smart;

import com.nova.smart.config.Database;
import com.nova.smart.controller.MainController;
import com.nova.smart.controller.Logo;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** JavaFX application entry point. */
public final class App extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Database database = new Database();
        database.initialize();
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/main_view.fxml"));
        Scene scene = new Scene(loader.load(), 1280, 820);
        scene.getStylesheets().add(App.class.getResource("/css/main_style.css").toExternalForm());
        MainController controller = loader.getController();
        controller.initializeApplication(database, stage);
        Logo.window(stage);
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
