package com.atomquest.portal.config;

import com.atomquest.portal.service.WebSocketNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedisWebSocketBridge implements MessageListener {

    private final WebSocketNotificationService notificationService;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
        if (!channel.startsWith(WebSocketNotificationService.REDIS_CHANNEL_PREFIX)) {
            return;
        }
        String userIdRaw = channel.substring(WebSocketNotificationService.REDIS_CHANNEL_PREFIX.length());
        try {
            UUID userId = UUID.fromString(userIdRaw);
            String payload = new String(message.getBody(), StandardCharsets.UTF_8);
            notificationService.deliverLocally(userId, payload);
        } catch (IllegalArgumentException ex) {
            log.debug("Ignoring Redis WS message on channel {}", channel);
        }
    }
}
