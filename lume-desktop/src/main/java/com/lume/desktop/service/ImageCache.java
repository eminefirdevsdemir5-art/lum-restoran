package com.lume.desktop.service;

import javafx.scene.image.Image;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Yerel (internetsiz) ve yüklenmiş görseller için yüksek performanslı görsel önbelleği.
 */
public final class ImageCache {

    private static final Map<String, Image> CACHE = new ConcurrentHashMap<>();

    private ImageCache() {}

    public static Image load(String path, String apiBaseUrl, double w, double h) {
        if (path == null || path.isBlank()) {
            return loadResource("/images/brand/restaurant_hero.png", w, h);
        }
        if (path.startsWith("/api/v1/files/") && apiBaseUrl != null) {
            String fullUrl = apiBaseUrl + path;
            return CACHE.computeIfAbsent(fullUrl + "_" + (int) w,
                    k -> new Image(fullUrl, w, h, true, true, true));
        }
        return loadResource(path, w, h);
    }

    public static Image loadResource(String resourcePath, double w, double h) {
        String key = resourcePath + "_" + (int) w + "x" + (int) h;
        return CACHE.computeIfAbsent(key, k -> {
            try (InputStream is = ImageCache.class.getResourceAsStream(resourcePath)) {
                if (is != null) {
                    return new Image(is, w, h, true, true);
                }
            } catch (Exception ignored) {}
            try (InputStream fallback = ImageCache.class.getResourceAsStream("/images/brand/lume_logo.png")) {
                if (fallback != null) {
                    return new Image(fallback, w, h, true, true);
                }
            } catch (Exception ignored) {}
            return null;
        });
    }
}
