package com.atomquest.portal.controller.v1;

import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.dto.system.SystemInfoResponse;
import com.atomquest.portal.service.IntegrationModeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
public class SystemController {

    private final AtomQuestProperties properties;
    private final IntegrationModeService integrationModeService;

    @GetMapping("/info")
    public SystemInfoResponse systemInfo() {
        return new SystemInfoResponse(
                properties.getAppName(),
                properties.getEnvironment(),
                integrationModeService.aiMode(),
                integrationModeService.blockchainMode(),
                integrationModeService.ssoMode(),
                integrationModeService.emailMode(),
                integrationModeService.teamsMode());
    }
}
