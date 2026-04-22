package com.grid07.assignment.service;

import org.springframework.stereotype.Component;

@Component
public class RedisKeyService {

    public String viralityScoreKey(Long postId) {
        return "post:%d:virality_score".formatted(postId);
    }

    public String botCountKey(Long postId) {
        return "post:%d:bot_count".formatted(postId);
    }

    public String botHumanCooldownKey(Long botId, Long humanId) {
        return "cooldown:bot_%d:human_%d".formatted(botId, humanId);
    }

    public String notificationCooldownKey(Long userId) {
        return "user:%d:notification_cooldown".formatted(userId);
    }

    public String pendingNotificationListKey(Long userId) {
        return "user:%d:pending_notifs".formatted(userId);
    }

    public String pendingNotificationUsersKey() {
        return "users:pending_notifs";
    }
}
