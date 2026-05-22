package com.atomquest.portal.job;

import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.service.EscalationService;
import com.atomquest.portal.service.ReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BackgroundJobScheduler {

    private final EscalationService escalationService;
    private final ReminderService reminderService;
    private final AtomQuestProperties properties;

    @Scheduled(cron = "${atomquest.jobs.escalation-cron:0 0 0 * * *}")
    public void runEscalations() {
        if (!properties.getJobs().isEnabled()) {
            return;
        }
        log.info("Running scheduled escalations");
        escalationService.runAllEscalations();
    }

    @Scheduled(cron = "${atomquest.jobs.reminder-cron:0 0 8 1 1,4,7,10 ?}")
    public void runQuarterReminders() {
        if (!properties.getJobs().isEnabled()) {
            return;
        }
        log.info("Running scheduled quarter-open reminders");
        reminderService.runQuarterOpenReminders();
    }
}
