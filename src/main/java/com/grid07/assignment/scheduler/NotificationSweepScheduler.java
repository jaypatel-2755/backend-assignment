package com.grid07.assignment.scheduler;

import com.grid07.assignment.service.NotificationService;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationSweepScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationSweepScheduler.class);

    private final NotificationService notificationService;

    public NotificationSweepScheduler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Scheduled(fixedRate = 300_000)
    public void sweepPendingNotifications() {
        Set<String> userIds = notificationService.pendingUserIds();
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        for (String userIdValue : userIds) {
            Long userId = Long.valueOf(userIdValue);
            List<String> messages = notificationService.drainPendingNotifications(userId);
            if (messages.isEmpty()) {
                continue;
            }

            String firstActor = actorFrom(messages.get(0));
            int others = Math.max(0, messages.size() - 1);
            log.info(
                    "Summarized Push Notification to User {}: {} and {} others interacted with your posts.",
                    userId,
                    firstActor,
                    others
            );
        }
    }

    private String actorFrom(String message) {
        int repliedIndex = message.indexOf(" replied");
        if (repliedIndex <= 0) {
            return "A bot";
        }
        return message.substring(0, repliedIndex);
    }
}
