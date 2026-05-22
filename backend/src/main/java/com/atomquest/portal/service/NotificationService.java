package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import jakarta.mail.internet.MimeMessage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class NotificationService {

    private static final Path LOG_PATH = Path.of("notifications.log.jsonl");

    private final IntegrationModeService integrationModeService;
    private final AtomQuestProperties properties;
    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final WebClient teamsWebClient;

    public NotificationService(
            IntegrationModeService integrationModeService,
            AtomQuestProperties properties,
            JavaMailSender mailSender,
            ObjectMapper objectMapper,
            @Qualifier("teamsWebClient") WebClient teamsWebClient
    ) {
        this.integrationModeService = integrationModeService;
        this.properties = properties;
        this.mailSender = mailSender;
        this.objectMapper = objectMapper;
        this.teamsWebClient = teamsWebClient;
    }

    private final CopyOnWriteArrayList<Map<String, Object>> inMemoryLog = new CopyOnWriteArrayList<>();

    @Async("notificationExecutor")
    public void sendGoalSubmittedEmail(String toEmail, String employeeName, String deepLink) {
        String subject = "Goals submitted for review";
        String body = "<p>%s submitted their goal sheet.</p><p><a href=\"%s\">Review in AtomQuest</a></p>"
                .formatted(employeeName, deepLink);
        sendEmail(toEmail, subject, body, deepLink);
    }

    @Async("notificationExecutor")
    public void sendGoalSubmittedTeams(String managerName, String employeeName, String deepLink) {
        sendTeamsCard(
                "Goal sheet submitted",
                "%s submitted goals — review in AtomQuest".formatted(employeeName),
                deepLink);
    }

    @Async("notificationExecutor")
    public void sendGoalApprovedEmail(String toEmail, String goalTitle, String managerName, String deepLink) {
        String subject = "Goal approved: " + goalTitle;
        String body = "<p>Your goal <strong>%s</strong> was approved by %s.</p><p><a href=\"%s\">View</a></p>"
                .formatted(goalTitle, managerName, deepLink);
        sendEmail(toEmail, subject, body, deepLink);
    }

    @Async("notificationExecutor")
    public void sendGoalApprovedTeams(String goalTitle, String managerName, String deepLink) {
        sendTeamsCard("Goal approved", "%s approved: %s".formatted(managerName, goalTitle), deepLink);
    }

    @Async("notificationExecutor")
    public void sendGoalReturnedEmail(String toEmail, String goalTitle, String comment, String deepLink) {
        String subject = "Goal returned: " + goalTitle;
        String body = "<p>Your goal was returned with feedback:</p><blockquote>%s</blockquote><p><a href=\"%s\">Edit goals</a></p>"
                .formatted(comment, deepLink);
        sendEmail(toEmail, subject, body, deepLink);
    }

    @Async("notificationExecutor")
    public void sendGoalReturnedTeams(String goalTitle, String deepLink) {
        sendTeamsCard("Goal returned", "Returned: %s — employee action needed".formatted(goalTitle), deepLink);
    }

    @Async("notificationExecutor")
    public void sendBulkApprovedEmail(String toEmail, int count, String managerName, String deepLink) {
        String subject = count + " goals approved";
        String body = "<p>%s approved %d goal(s).</p><p><a href=\"%s\">View</a></p>"
                .formatted(managerName, count, deepLink);
        sendEmail(toEmail, subject, body, deepLink);
    }

    @Async("notificationExecutor")
    public void sendEscalationEmail(String toEmail, String message, String deepLink) {
        sendEmail(toEmail, "AtomQuest escalation", "<p>%s</p><p><a href=\"%s\">Open portal</a></p>".formatted(message, deepLink), deepLink);
    }

    @Async("notificationExecutor")
    public void sendQuarterReminderEmail(String toEmail, String quarter, String deepLink) {
        String subject = quarter + " check-in window is open";
        String body = "<p>The %s quarterly check-in window is now open.</p><p><a href=\"%s\">Log check-ins</a></p>"
                .formatted(quarter, deepLink);
        sendEmail(toEmail, subject, body, deepLink);
    }

    public List<Map<String, Object>> getNotificationLog() {
        List<Map<String, Object>> fileEntries = readLogFile();
        List<Map<String, Object>> combined = new ArrayList<>(fileEntries);
        combined.addAll(inMemoryLog);
        combined.sort((a, b) -> {
            String ta = String.valueOf(a.get("timestamp"));
            String tb = String.valueOf(b.get("timestamp"));
            return tb.compareTo(ta);
        });
        return combined;
    }

    private void sendEmail(String to, String subject, String htmlBody, String deepLink) {
        Map<String, Object> entry = baseEntry("email");
        entry.put("to", to);
        entry.put("subject", subject);
        entry.put("body", htmlBody);
        entry.put("deep_link", deepLink);

        if ("live".equals(integrationModeService.emailMode())) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                AtomQuestProperties.Integrations.Email email = properties.getIntegrations().getEmail();
                helper.setFrom(email.getFrom(), email.getFromName());
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(htmlBody, true);
                mailSender.send(message);
            } catch (Exception ex) {
                entry.put("error", ex.getMessage());
                log.warn("Email send failed: {}", ex.getMessage());
            }
        }
        persistLog(entry);
    }

    private void sendTeamsCard(String title, String text, String deepLink) {
        Map<String, Object> entry = baseEntry("teams");
        entry.put("title", title);
        entry.put("text", text);
        entry.put("deep_link", deepLink);

        if ("live".equals(integrationModeService.teamsMode())) {
            try {
                String webhook = properties.getIntegrations().getTeams().getWebhookUrl();
                Map<String, Object> card = Map.of(
                        "@type", "MessageCard",
                        "@context", "http://schema.org/extensions",
                        "summary", title,
                        "themeColor", "2563EB",
                        "title", title,
                        "text", text,
                        "potentialAction", List.of(Map.of(
                                "@type", "OpenUri",
                                "name", "Open AtomQuest",
                                "targets", List.of(Map.of("os", "default", "uri", deepLink)))));
                teamsWebClient.post()
                        .uri(webhook)
                        .bodyValue(card)
                        .retrieve()
                        .toBodilessEntity()
                        .block();
            } catch (Exception ex) {
                entry.put("error", ex.getMessage());
                log.warn("Teams send failed: {}", ex.getMessage());
            }
        }
        persistLog(entry);
    }

    private Map<String, Object> baseEntry(String channel) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("channel", channel);
        entry.put("timestamp", Instant.now().toString());
        return entry;
    }

    private void persistLog(Map<String, Object> entry) {
        inMemoryLog.add(0, entry);
        if (inMemoryLog.size() > 500) {
            inMemoryLog.subList(500, inMemoryLog.size()).clear();
        }
        try {
            String line = objectMapper.writeValueAsString(entry) + System.lineSeparator();
            Files.writeString(LOG_PATH, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ex) {
            log.debug("Could not append notifications log: {}", ex.getMessage());
        }
    }

    private List<Map<String, Object>> readLogFile() {
        if (!Files.exists(LOG_PATH)) {
            return Collections.emptyList();
        }
        try {
            List<Map<String, Object>> entries = new ArrayList<>();
            for (String line : Files.readAllLines(LOG_PATH)) {
                if (line.isBlank()) {
                    continue;
                }
                entries.add(objectMapper.readValue(line, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}));
            }
            Collections.reverse(entries);
            return entries;
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }
}
