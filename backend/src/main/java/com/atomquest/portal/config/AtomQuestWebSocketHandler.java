package com.atomquest.portal.config;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

/**
 * Raw WebSocket endpoint at {@code /ws?token=<jwt>} — matches FastAPI {@code websocket.py}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AtomQuestWebSocketHandler extends TextWebSocketHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final WebSocketSessionRegistry sessionRegistry;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID userId = resolveUserId(session);
        if (userId == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Unauthorized"));
            return;
        }
        session.getAttributes().put("userId", userId);
        sessionRegistry.register(userId, session);
        log.debug("WebSocket connected user={}", userId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // FastAPI reads but ignores client messages — keep-alive/no-op.
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Object userId = session.getAttributes().get("userId");
        if (userId instanceof UUID uuid) {
            sessionRegistry.unregister(uuid, session);
        }
    }

    private UUID resolveUserId(WebSocketSession session) {
        String token = extractToken(session);
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            Claims claims = jwtTokenProvider.decodeToken(token);
            if (!jwtTokenProvider.isAccessToken(claims)) {
                return null;
            }
            return jwtTokenProvider.getUserId(claims);
        } catch (InvalidJwtTokenException | IllegalArgumentException ex) {
            return null;
        }
    }

    private String extractToken(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null) {
            return null;
        }
        String query = uri.getQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2 && "token".equals(kv[0])) {
                    return kv[1];
                }
            }
        }
        Map<String, Object> attributes = session.getAttributes();
        Object authHeader = attributes.get("Authorization");
        if (authHeader instanceof String header && header.toLowerCase().startsWith("bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
