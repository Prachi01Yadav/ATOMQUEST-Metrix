package com.atomquest.portal.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

@Data
@ConfigurationProperties(prefix = "atomquest")
public class AtomQuestProperties {

    private String appName = "AtomQuest Goal Portal";
    private String environment = "production";
    private boolean debug;
    private String secretKey;
    private String corsOrigins = "http://localhost:5173,http://localhost:80";
    private String appBaseUrl = "http://localhost:5174";
    private Jwt jwt = new Jwt();
    private Integrations integrations = new Integrations();
    private Websocket websocket = new Websocket();
    private Jobs jobs = new Jobs();

    public List<String> getCorsOriginList() {
        return parseCommaSeparatedOrigins(corsOrigins);
    }

    /** Origins for raw WebSocket and STOMP; falls back to {@link #corsOrigins} when unset. */
    public List<String> getWebSocketAllowedOriginList() {
        String origins = websocket.getAllowedOrigins();
        if (origins == null || origins.isBlank()) {
            return getCorsOriginList();
        }
        return parseCommaSeparatedOrigins(origins);
    }

    private static List<String> parseCommaSeparatedOrigins(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }

    @Data
    public static class Jwt {
        private String algorithm = "HS256";
        private String secret;
        private int accessTokenExpirationMinutes = 60;
        private int refreshTokenExpirationDays = 7;
    }

    @Data
    public static class Integrations {
        private Ai ai = new Ai();
        private Blockchain blockchain = new Blockchain();
        private Sso sso = new Sso();
        private Email email = new Email();
        private Teams teams = new Teams();

        @Data
        public static class Ai {
            /** auto | mock | live */
            private String mode = "auto";
            private String anthropicApiKey = "";
            private String anthropicModel = "claude-sonnet-4-20250514";
            private int cacheTtlSeconds = 3600;
        }

        @Data
        public static class Blockchain {
            /** mock | live */
            private String mode = "mock";
            private String polygonRpcUrl = "https://rpc-amoy.polygon.technology/";
            private String polygonContractAddress = "";
            private String polygonPrivateKey = "";
            private String polygonScanBaseUrl = "https://amoy.polygonscan.com/tx/";
            private String mockLedgerPath = "mock_blockchain.json";
        }

        @Data
        public static class Sso {
            private String mode = "mock";
        }

        @Data
        public static class Email {
            private String mode = "auto";
            private String from = "noreply@atomquest.demo";
            private String fromName = "AtomQuest";
        }

        @Data
        public static class Teams {
            private String mode = "auto";
            private String webhookUrl = "";
        }
    }

    @Data
    public static class Websocket {
        private String endpoint = "/ws";
        private String allowedOrigins;
    }

    @Data
    public static class Jobs {
        private String escalationCron = "0 0 0 * * *";
        private String reminderCron = "0 0 9 * * MON";
        private boolean enabled = true;
    }
}
