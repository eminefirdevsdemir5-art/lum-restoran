package com.lume.desktop.ui;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Animasyonlu lüks JavaFX Toast bildirim yöneticisi.
 */
public final class ToastManager {

    public enum ToastType {
        SUCCESS("#2E7D32", "✓"),
        INFO("#C5A46D", "✦"),
        WARNING("#E65100", "⚠"),
        ERROR("#C62828", "✕");

        final String accent;
        final String icon;
        ToastType(String accent, String icon) { this.accent = accent; this.icon = icon; }
    }

    private ToastManager() {}

    public static void show(Window owner, String title, String message, ToastType type) {
        if (owner == null || !owner.isShowing()) return;
        Platform.runLater(() -> {
            Popup popup = new Popup();
            popup.setAutoFix(true);
            popup.setAutoHide(true);

            Label iconLbl = new Label(type.icon);
            iconLbl.setStyle("-fx-text-fill: " + type.accent + "; -fx-font-size: 16px; -fx-font-weight: bold;");

            Label textLbl = new Label(title + (message != null && !message.isBlank() ? "\n" + message : ""));
            textLbl.setTextFill(Color.web("#F5F0E6"));
            textLbl.setWrapText(true);
            textLbl.setMaxWidth(340);
            textLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #F5F0E6;");

            HBox box = new HBox(10, iconLbl, textLbl);
            box.setAlignment(Pos.CENTER_LEFT);
            box.setStyle("-fx-background-color: #232323; -fx-border-color: " + type.accent
                    + "; -fx-border-width: 1.5; -fx-background-radius: 12; -fx-border-radius: 12; "
                    + "-fx-padding: 12 18 12 14; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 16, 0.2, 0, 6);");

            StackPane root = new StackPane(box);
            root.setOpacity(0);
            popup.getContent().add(root);

            double x = owner.getX() + owner.getWidth() - 390;
            double y = owner.getY() + 68;
            popup.show(owner, Math.max(20, x), Math.max(20, y));

            FadeTransition fadeIn = new FadeTransition(Duration.millis(220), root);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);

            PauseTransition hold = new PauseTransition(Duration.seconds(3.2));

            FadeTransition fadeOut = new FadeTransition(Duration.millis(320), root);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> popup.hide());

            new SequentialTransition(fadeIn, hold, fadeOut).play();
        });
    }
}
