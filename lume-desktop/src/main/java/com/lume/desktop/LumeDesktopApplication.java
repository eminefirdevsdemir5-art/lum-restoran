package com.lume.desktop;

import com.lume.desktop.controller.SplashController;
import com.lume.desktop.ui.ThemeManager;
import com.lume.desktop.ui.UiHelper;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Lumé Restaurant Windows JavaFX Masaüstü Uygulaması Ana Sınıfı.
 */
public class LumeDesktopApplication extends Application {

    public static String resolveApiBaseUrl() {
        String env = System.getenv("LUME_API_BASE_URL");
        if (env != null && !env.isBlank()) return env.trim();
        String prop = System.getProperty("lume.api.url");
        if (prop != null && !prop.isBlank()) return prop.trim();
        String port = System.getenv("LUME_BACKEND_PORT");
        if (port != null && !port.isBlank()) return "http://localhost:" + port.trim();
        return "http://localhost:8085";
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/splash.fxml"));
        Parent root = loader.load();
        SplashController ctrl = loader.getController();

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        ThemeManager.applyTheme(scene, false);

        primaryStage.initStyle(StageStyle.TRANSPARENT);
        primaryStage.setTitle("Lumé Restaurant – A Taste of Elegance");
        UiHelper.applyAppIcon(primaryStage);
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
        primaryStage.show();

        ctrl.init(primaryStage, resolveApiBaseUrl());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
