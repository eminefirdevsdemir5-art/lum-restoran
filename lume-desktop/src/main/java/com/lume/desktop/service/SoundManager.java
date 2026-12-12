package com.lume.desktop.service;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Mutfak ve garson bildirimleri için yerel WAV ses yöneticisi (internetsiz çalışır).
 */
public final class SoundManager {

    private static final AtomicBoolean muted = new AtomicBoolean(false);

    private SoundManager() {}

    public static boolean isMuted() { return muted.get(); }
    public static void setMuted(boolean m) { muted.set(m); }

    public static void playNewOrder() { play("/sounds/new_order.wav"); }
    public static void playOrderReady() { play("/sounds/order_ready.wav"); }
    public static void playNotification() { play("/sounds/notification.wav"); }

    private static void play(String resourcePath) {
        if (muted.get()) return;
        Thread t = new Thread(() -> {
            try (InputStream is = SoundManager.class.getResourceAsStream(resourcePath)) {
                if (is == null) return;
                try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(is))) {
                    Clip clip = AudioSystem.getClip();
                    clip.open(ais);
                    clip.start();
                }
            } catch (Exception ignored) {
            }
        }, "lume-sound");
        t.setDaemon(true);
        t.start();
    }
}
