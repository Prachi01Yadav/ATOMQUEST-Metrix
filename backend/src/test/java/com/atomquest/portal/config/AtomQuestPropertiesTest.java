package com.atomquest.portal.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AtomQuestPropertiesTest {

    @Test
    void parsesCommaSeparatedCorsOrigins() {
        AtomQuestProperties properties = new AtomQuestProperties();
        properties.setCorsOrigins("https://my-app.vercel.app, http://localhost:3000 , ");

        assertThat(properties.getCorsOriginList())
                .containsExactly("https://my-app.vercel.app", "http://localhost:3000");
    }

    @Test
    void websocketAllowedOriginsFallBackToCorsOrigins() {
        AtomQuestProperties properties = new AtomQuestProperties();
        properties.setCorsOrigins("http://localhost:5173");

        assertThat(properties.getWebSocketAllowedOriginList())
                .containsExactly("http://localhost:5173");
    }

    @Test
    void websocketAllowedOriginsUseDedicatedPropertyWhenSet() {
        AtomQuestProperties properties = new AtomQuestProperties();
        properties.setCorsOrigins("http://localhost:5173");
        properties.getWebsocket().setAllowedOrigins("https://app.onrender.com,https://app.vercel.app");

        assertThat(properties.getWebSocketAllowedOriginList())
                .containsExactly("https://app.onrender.com", "https://app.vercel.app");
    }
}
