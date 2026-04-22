package com.grid07.assignment.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.redis")
public class AppProperties {

    private long botReplyLimit = 100;
    private int maxCommentDepth = 20;
    private Duration botHumanCooldown = Duration.ofMinutes(10);
    private Duration notificationCooldown = Duration.ofMinutes(15);

    public long getBotReplyLimit() {
        return botReplyLimit;
    }

    public void setBotReplyLimit(long botReplyLimit) {
        this.botReplyLimit = botReplyLimit;
    }

    public int getMaxCommentDepth() {
        return maxCommentDepth;
    }

    public void setMaxCommentDepth(int maxCommentDepth) {
        this.maxCommentDepth = maxCommentDepth;
    }

    public Duration getBotHumanCooldown() {
        return botHumanCooldown;
    }

    public void setBotHumanCooldown(Duration botHumanCooldown) {
        this.botHumanCooldown = botHumanCooldown;
    }

    public Duration getNotificationCooldown() {
        return notificationCooldown;
    }

    public void setNotificationCooldown(Duration notificationCooldown) {
        this.notificationCooldown = notificationCooldown;
    }
}
