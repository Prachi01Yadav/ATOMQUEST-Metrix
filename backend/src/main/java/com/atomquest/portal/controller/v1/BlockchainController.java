package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.blockchain.VerifyResponse;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.service.BlockchainService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/blockchain")
@RequiredArgsConstructor
public class BlockchainController {

    private final BlockchainService blockchainService;
    private final GoalRepository goalRepository;

    @GetMapping("/verify/{goalId}")
    @PreAuthorize("isAuthenticated()")
    public VerifyResponse verify(@PathVariable UUID goalId) {
        Goal goal = goalRepository.findById(goalId).orElse(null);
        String expectedHash = goal != null ? blockchainService.hashGoalState(goal) : "";
        String txHash = goal != null ? goal.getBlockchainTxHash() : null;
        Map<String, Object> result = blockchainService.verifyGoalOnChain(goalId, expectedHash, txHash);
        return VerifyResponse.fromMap(result);
    }
}
