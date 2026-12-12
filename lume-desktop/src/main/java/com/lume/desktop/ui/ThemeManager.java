package com.lume.desktop.ui;

import javafx.scene.Scene;

/**
 * Açık (Krem/Altın/Zümrüt) ve Koyu (Antrasit/Altın) tema yöneticisi.
 */
public final class ThemeManager {

    private static final String BASE_CSS = ThemeManager.class.getResource("/css/base.css").toExternalForm();
    private static final String LIGHT_CSS = ThemeManager.class.getResource("/css/light-theme.css").toExternalForm();
    private static final String DARK_CSS = ThemeManager.class.getResource("/css/dark-theme.css").toExternalForm();

    private ThemeManager() {}

    public static void applyTheme(Scene scene, boolean dark) {
        if (scene == null) return;
        scene.getStylesheets().clear();
        scene.getStylesheets().add(BASE_CSS);
        scene.getStylesheets().add(dark ? DARK_CSS : LIGHT_CSS);
    }
}
