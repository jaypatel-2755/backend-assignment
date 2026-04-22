package com.grid07.assignment.service;

import com.grid07.assignment.config.AppProperties;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final RedisTemplate<String, String> redisTemplate;
    private final RedisKeyService redisKeyService;
    private final AppProperties appProperties;

    public NotificationService(
            RedisTemplate<String, String> redisTemplate,
            RedisKeyService redisKeyService,
            AppProperties appProperties
    ) {
        this.redisTemplate = redisTemplate;
        this.redisKeyService = redisKeyService;
        this.appProperties = appProperties;
    }

    public void notifyBotInteraction(Long userId, String botName, Long postId) {
        String cooldownKey = redisKeyService.notificationCooldownKey(userId);
        String message = "%s replied to your post %d".formatted(botName, postId);

        Boolean isFirstNotification = redisTemplate.opsForValue().setIfAbsent(
                cooldownKey,
                "1",
                appProperties.getNotificationCooldown()
        );

        if (Boolean.TRUE.equals(isFirstNotification)) {
            log.info("Push Notification Sent to User {}: {}", userId, message);
            return;
        }

        redisTemplate.opsForList().rightPush(redisKeyService.pendingNotificationListKey(userId), message);
        redisTemplate.opsForSet().add(redisKeyService.pendingNotificationUsersKey(), String.valueOf(userId));
        log.info("Queued notification for User {}: {}", userId, message);
    }

    public Set<String> pendingUserIds() {
        return redisTemplate.opsForSet().members(redisKeyService.pendingNotificationUsersKey());
    }

    public List<String> drainPendingNotifications(Long userId) {
        String listKey = redisKeyService.pendingNotificationListKey(userId);
        List<String> messages = redisTemplate.opsForList().range(listKey, 0, -1);
        redisTemplate.delete(listKey);
        redisTemplate.opsForSet().remove(redisKeyService.pendingNotificationUsersKey(), String.valueOf(userId));
        return messages == null ? List.of() : messages;
    }

    public Duration notificationCooldown() {
        return appProperties.getNotificationCooldown();
    }
}
