package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.Quarter;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.CycleRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReminderService {

    private final CycleRepository cycleRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AtomQuestProperties properties;

    /**
     * Sends quarter-open check-in reminders when a quarter window opened within the last 7 days.
     */
    public Map<String, Object> runQuarterOpenReminders() {
        Cycle cycle = cycleRepository.findByActiveTrue().orElse(null);
        if (cycle == null) {
            return Map.of("sent", 0, "message", "No active cycle");
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        int sent = 0;
        for (Quarter quarter : Quarter.values()) {
            LocalDate open = CycleService.quarterOpenDate(cycle, quarter);
            if (today.isBefore(open) || today.isAfter(open.plusDays(7))) {
                continue;
            }
            String deepLink = properties.getAppBaseUrl() + "/employee/checkins";
            for (User employee : userRepository.findByRole(Role.EMPLOYEE)) {
                notificationService.sendQuarterReminderEmail(
                        employee.getEmail(), quarter.getValue(), deepLink);
                sent++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sent", sent);
        result.put("message", "Quarter-open reminders dispatched");
        log.info("Quarter-open reminders sent: {}", sent);
        return result;
    }
}
