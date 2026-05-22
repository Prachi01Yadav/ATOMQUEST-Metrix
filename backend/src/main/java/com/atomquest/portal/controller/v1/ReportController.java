package com.atomquest.portal.controller.v1;

import com.atomquest.portal.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/achievement")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ResponseEntity<byte[]> achievement(
            @RequestParam("cycle_id") UUID cycleId,
            @RequestParam(value = "department", required = false) String department,
            @RequestParam(value = "format", defaultValue = "csv") String format
    ) {
        byte[] body = reportService.achievementReport(cycleId, department, format);
        String contentType = "xlsx".equalsIgnoreCase(format)
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                : "text/csv";
        String filename = "achievement." + ("xlsx".equalsIgnoreCase(format) ? "xlsx" : "csv");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(body);
    }

    @GetMapping("/completion-dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> completionDashboard(@RequestParam("cycle_id") UUID cycleId) {
        return reportService.completionDashboard(cycleId);
    }

    @GetMapping("/employee-checkin-matrix")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> employeeCheckinMatrix(@RequestParam("cycle_id") UUID cycleId) {
        return reportService.employeeCheckinMatrix(cycleId);
    }
}
