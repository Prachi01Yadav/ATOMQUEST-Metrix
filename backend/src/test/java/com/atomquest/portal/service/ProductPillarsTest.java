package com.atomquest.portal.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class ProductPillarsTest {

    @Autowired
    private AiService aiService;

    @Autowired
    private BlockchainService blockchainService;

    @Autowired
    private IntegrationModeService integrationModeService;

    @Test
    void aiMockModeReturnsDeterministicScore() {
        assertThat(integrationModeService.aiMode()).isEqualTo("mock");

        Map<String, Object> result = aiService.scoreGoal(Map.of(
                "title", "Increase NPS",
                "thrust_area", "Customer",
                "uom_type", "numeric_min",
                "weightage", 25));

        assertThat(result.get("score")).isEqualTo(7);
        assertThat(result.get("suggestions")).isInstanceOf(List.class);
    }

    @Test
    void blockchainMockModePublishesAndVerifies() {
        UUID goalId = UUID.randomUUID();
        String hash = "abc123def456";

        String txHash = blockchainService.publishHash(goalId, hash);
        assertThat(txHash).startsWith("0xmock");

        Map<String, Object> verification = blockchainService.verifyGoalOnChain(goalId, hash, txHash);
        assertThat(verification.get("verified")).isEqualTo(true);
    }

    @Test
    void systemIntegrationModesAreMockInDev() {
        assertThat(integrationModeService.blockchainMode()).isEqualTo("mock");
        assertThat(integrationModeService.aiMode()).isEqualTo("mock");
    }
}
