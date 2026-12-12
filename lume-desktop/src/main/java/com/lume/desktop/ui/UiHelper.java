package com.lume.desktop.ui;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * JavaFX Application Thread'in asla donmaması için arka plan görev yürütücüsü,
 * animasyonlu geçişler ve skeleton yükleme bileşenleri.
 */
public final class UiHelper {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(8, r -> {
        Thread t = new Thread(r, "lume-bg-worker");
        t.setDaemon(true);
        return t;
    });

    private UiHelper() {}

    public static <T> void runAsync(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return work.get();
            }
        };
        task.setOnSucceeded(e -> {
            if (onSuccess != null) onSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            if (onError != null) onError.accept(task.getException());
        });
        POOL.submit(task);
    }

    public static void runAsyncVoid(Runnable work, Runnable onSuccess, Consumer<Throwable> onError) {
        runAsync(() -> {
            work.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) onSuccess.run();
        }, onError);
    }

    public static void fadeIn(Node node) {
        if (node == null) return;
        node.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(240), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    public static VBox createSkeletonCards(int count) {
        VBox box = new VBox(12);
        box.setPadding(new Insets(16));
        for (int i = 0; i < count; i++) {
            HBox row = new HBox(14);
            for (int c = 0; c < 3; c++) {
                Region sk = new Region();
                sk.getStyleClass().add("skeleton-box");
                sk.setPrefSize(260, 110);
                FadeTransition pulse = new FadeTransition(Duration.millis(850), sk);
                pulse.setFromValue(0.45);
                pulse.setToValue(0.9);
                pulse.setAutoReverse(true);
                pulse.setCycleCount(FadeTransition.INDEFINITE);
                pulse.play();
                row.getChildren().add(sk);
            }
            box.getChildren().add(row);
        }
        return box;
    }

    public static void applyAppIcon(Stage stage) {
        try (InputStream is = UiHelper.class.getResourceAsStream("/icons/lume_icon.png")) {
            if (is != null) {
                stage.getIcons().setAll(new Image(is));
            }
        } catch (Exception ignored) {}
    }

    public static void openFileExternally(File file) {
        if (file == null || !file.exists()) return;
        POOL.submit(() -> {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            try {
                if (os.contains("mac")) {
                    new ProcessBuilder("open", file.getAbsolutePath()).start();
                } else if (os.contains("nix") || os.contains("nux")) {
                    new ProcessBuilder("xdg-open", file.getAbsolutePath()).start();
                } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(file);
                } else if (os.contains("win")) {
                    new ProcessBuilder("cmd", "/c", "start", "", file.getAbsolutePath()).start();
                }
            } catch (Exception ignored) {
            }
        });
    }

    public static void openUrlExternally(String url) {
        if (url == null || url.isBlank()) return;
        POOL.submit(() -> {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            try {
                if (os.contains("mac")) {
                    new ProcessBuilder("open", url).start();
                } else if (os.contains("nix") || os.contains("nux")) {
                    new ProcessBuilder("xdg-open", url).start();
                } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI.create(url));
                } else if (os.contains("win")) {
                    new ProcessBuilder("cmd", "/c", "start", "", url).start();
                }
            } catch (Exception ignored) {
            }
        });
    }

    public static String cleanError(Throwable ex) {
        if (ex == null) return "Bilinmeyen hata";
        Throwable cur = ex;
        while (cur.getCause() != null && cur.getCause() != cur) {
            if (cur.getMessage() != null && !cur.getMessage().isBlank()) break;
            cur = cur.getCause();
        }
        return cur.getMessage() != null ? cur.getMessage() : cur.getClass().getSimpleName();
    }
}
