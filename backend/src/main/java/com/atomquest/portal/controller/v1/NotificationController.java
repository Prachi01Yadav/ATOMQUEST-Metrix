package com.atomquest.portal.controller.v1;

import com.atomquest.portal.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/log")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> log() {
        return notificationService.getNotificationLog();
    }
}
