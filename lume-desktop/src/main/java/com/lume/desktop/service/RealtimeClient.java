package com.lume.desktop.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lume.common.dto.OperationsDtos.RealtimeEventDto;
import javafx.application.Platform;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Otomatik yeniden bağlanma destekli JavaFX gerçek zamanlı WebSocket istemcisi.
 */
public class RealtimeClient {

    private final String wsBaseUrl;
    private final String jwtToken;
    private final ObjectMapper mapper;
    private final List<Consumer<RealtimeEventDto>> listeners = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "lume-ws-reconnect");
        t.setDaemon(true);
        return t;
    });

    private volatile WebSocket activeSocket;
    private volatile boolean closedManually = false;

    public RealtimeClient(String httpBaseUrl, String jwtToken) {
        this.wsBaseUrl = httpBaseUrl.replaceFirst("^http", "ws") + "/ws/realtime";
        this.jwtToken = jwtToken;
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public void addListener(Consumer<RealtimeEventDto> listener) {
        listeners.add(listener);
    }

    public void connect() {
        closedManually = false;
        doConnect();
    }

    private void doConnect() {
        if (closedManually || jwtToken == null || jwtToken.isBlank()) return;
        try {
            HttpClient.newHttpClient().newWebSocketBuilder()
                    .buildAsync(URI.create(wsBaseUrl + "?token=" + jwtToken), new WebSocket.Listener() {
                        private final StringBuilder buf = new StringBuilder();

                        @Override
                        public void onOpen(WebSocket webSocket) {
                            activeSocket = webSocket;
                            webSocket.request(1);
                        }

                        @Override
                        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                            buf.append(data);
                            if (last) {
                                String payload = buf.toString();
                                buf.setLength(0);
                                handleMessage(payload);
                            }
                            webSocket.request(1);
                            return null;
                        }

                        @Override
                        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                            scheduleReconnect();
                            return null;
                        }

                        @Override
                        public void onError(WebSocket webSocket, Throwable error) {
                            scheduleReconnect();
                        }
                    })
                    .exceptionally(ex -> {
                        scheduleReconnect();
                        return null;
                    });
        } catch (Exception ex) {
            scheduleReconnect();
        }
    }

    private void handleMessage(String payload) {
        try {
            RealtimeEventDto ev = mapper.readValue(payload, RealtimeEventDto.class);
            Platform.runLater(() -> {
                for (Consumer<RealtimeEventDto> l : listeners) {
                    try { l.accept(ev); } catch (Exception ignored) {}
                }
            });
        } catch (Exception ignored) {}
    }

    private void scheduleReconnect() {
        if (closedManually) return;
        scheduler.schedule(this::doConnect, 4, TimeUnit.SECONDS);
    }

    public void disconnect() {
        closedManually = true;
        if (activeSocket != null) {
            try { activeSocket.sendClose(WebSocket.NORMAL_CLOSURE, "logout"); } catch (Exception ignored) {}
        }
        scheduler.shutdownNow();
    }
}
