package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.desktop.service.ApiClient;
import com.lume.desktop.service.ImageCache;
import com.lume.desktop.ui.StageRouter;
import com.lume.desktop.ui.UiHelper;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.Map;

/**
 * Uygulama açılış ekranı (Splash Screen).
 * Arka planda Spring Boot & MySQL bağlantısını doğrular, UI thread'i dondurmaz.
 */
public class SplashController {

    @FXML private ImageView logoView;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private HBox retryBox;

    private Stage stage;
    private String apiBaseUrl;

    public void init(Stage stage, String apiBaseUrl) {
        this.stage = stage;
        this.apiBaseUrl = apiBaseUrl;
        logoView.setImage(ImageCache.loadResource("/images/brand/lume_logo.png", 160, 160));
        checkBackend(0);
    }

    private void checkBackend(int attempt) {
        retryBox.setVisible(false);
        retryBox.setManaged(false);
        progressBar.setProgress(-1);
        statusLabel.setText(attempt == 0
                ? "Sistem hazırlanıyor... Backend ve veritabanı bağlantısı kontrol ediliyor."
                : "Sunucuya yeniden bağlanılıyor (Deneme " + (attempt + 1) + "/4)...");

        ApiClient client = new ApiClient(apiBaseUrl);
        UiHelper.runAsync(
                () -> client.get("/api/v1/system/health", new TypeReference<ApiResponse<Map<String, Object>>>() {}),
                health -> {
                    boolean demoMode = Boolean.TRUE.equals(health.get("demoMode"));
                    progressBar.setProgress(1.0);
                    statusLabel.setText("Bağlantı başarılı! Lumé Restaurant açılıyor...");
                    PauseTransition pt = new PauseTransition(Duration.millis(450));
                    pt.setOnFinished(e -> {
                        StageRouter.openLoginWindow(apiBaseUrl, demoMode);
                        stage.close();
                    });
                    pt.play();
                },
                err -> {
                    if (attempt < 3) {
                        PauseTransition retryDelay = new PauseTransition(Duration.seconds(1.5));
                        retryDelay.setOnFinished(e -> checkBackend(attempt + 1));
                        retryDelay.play();
                    } else {
                        progressBar.setProgress(0);
                        statusLabel.setText("Bağlantı hatası: Lumé Backend sunucusuna (" + apiBaseUrl + ") ulaşılamadı.\n"
                                + "Lütfen veritabanının ve backend uygulamasının çalıştığından emin olun.\n"
                                + "Detay: " + UiHelper.cleanError(err));
                        retryBox.setVisible(true);
                        retryBox.setManaged(true);
                    }
                }
        );
    }

    @FXML
    private void onRetry() {
        checkBackend(0);
    }

    @FXML
    private void onExit() {
        stage.close();
    }
}
