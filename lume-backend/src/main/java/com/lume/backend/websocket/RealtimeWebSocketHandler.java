package com.lume.backend.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lume.backend.security.JwtTokenProvider;
import com.lume.common.dto.OperationsDtos.RealtimeEventDto;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT yetkilendirmeli gerçek zamanlı WebSocket hub.
 * Dört rol (ADMIN, WAITER, KITCHEN, CUSTOMER) arasında anlık senkronizasyon sağlar.
 */
@Component
public class RealtimeWebSocketHandler extends TextWebSocketHandler {

    private record ClientMeta(WebSocketSession session, Long userId, String role) {}

    private final Map<String, ClientMeta> sessions = new ConcurrentHashMap<>();
    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;

    public RealtimeWebSocketHandler(JwtTokenProvider jwtTokenProvider, ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = extractToken(session);
        if (token == null || !jwtTokenProvider.validateToken(token)) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Geçersiz veya eksik JWT token"));
            return;
        }
        Long userId = jwtTokenProvider.getUserId(token);
        String role = jwtTokenProvider.getRole(token);
        sessions.put(session.getId(), new ClientMeta(session, userId, role));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
    }

    public void broadcast(RealtimeEventDto event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            TextMessage msg = new TextMessage(payload);
            for (ClientMeta meta : sessions.values()) {
                if (!meta.session().isOpen()) continue;
                boolean matchesRole = event.targetRole() == null || "ALL".equalsIgnoreCase(event.targetRole())
                        || event.targetRole().equalsIgnoreCase(meta.role())
                        || "ADMIN".equalsIgnoreCase(meta.role());
                boolean matchesUser = event.targetUserId() == null || event.targetUserId().equals(meta.userId())
                        || "ADMIN".equalsIgnoreCase(meta.role());
                if (matchesRole && matchesUser) {
                    synchronized (meta.session()) {
                        if (meta.session().isOpen()) {
                            meta.session().sendMessage(msg);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private String extractToken(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri != null && uri.getQuery() != null) {
            for (String part : uri.getQuery().split("&")) {
                if (part.startsWith("token=")) {
                    return part.substring(6);
                }
            }
        }
        var authHeaders = session.getHandshakeHeaders().get("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty() && authHeaders.get(0).startsWith("Bearer ")) {
            return authHeaders.get(0).substring(7);
        }
        return null;
    }
}
