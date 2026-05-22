package com.atomquest.portal.config;

import com.atomquest.portal.service.WebSocketNotificationService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
@ConditionalOnBean(RedisMessageListenerContainer.class)
@RequiredArgsConstructor
public class RedisWebSocketBridgeConfig {

    private final RedisMessageListenerContainer container;
    private final RedisWebSocketBridge bridge;

    @PostConstruct
    void registerListener() {
        container.addMessageListener(
                bridge,
                new PatternTopic(WebSocketNotificationService.REDIS_CHANNEL_PREFIX + "*"));
    }
}
