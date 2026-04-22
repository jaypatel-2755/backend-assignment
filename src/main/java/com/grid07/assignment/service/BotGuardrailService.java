package com.grid07.assignment.service;

import com.grid07.assignment.config.AppProperties;
import com.grid07.assignment.exception.TooManyRequestsException;
import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class BotGuardrailService {

    private static final Long COOLDOWN_BLOCKED = -1L;
    private static final Long HORIZONTAL_CAP_BLOCKED = -2L;

    private static final String RESERVE_BOT_REPLY_SCRIPT = """
            local botCountKey = KEYS[1]
            local cooldownKey = KEYS[2]
            local maxReplies = tonumber(ARGV[1])
            local cooldownSeconds = tonumber(ARGV[2])
            local useCooldown = ARGV[3]

            if useCooldown == '1' and redis.call('EXISTS', cooldownKey) == 1 then
                return -1
            end

            local botCount = redis.call('INCR', botCountKey)
            if botCount > maxReplies then
                redis.call('DECR', botCountKey)
                return -2
            end

            if useCooldown == '1' then
                local cooldownSet = redis.call('SET', cooldownKey, '1', 'EX', cooldownSeconds, 'NX')
                if not cooldownSet then
                    redis.call('DECR', botCountKey)
                    return -1
                end
            end

            return botCount
            """;

    private final RedisTemplate<String, String> redisTemplate;
    private final RedisKeyService redisKeyService;
    private final AppProperties appProperties;
    private final DefaultRedisScript<Long> reserveBotReplyScript;

    public BotGuardrailService(
            RedisTemplate<String, String> redisTemplate,
            RedisKeyService redisKeyService,
            AppProperties appProperties
    ) {
        this.redisTemplate = redisTemplate;
        this.redisKeyService = redisKeyService;
        this.appProperties = appProperties;
        this.reserveBotReplyScript = new DefaultRedisScript<>(RESERVE_BOT_REPLY_SCRIPT, Long.class);
    }

    public BotReplyReservation reserveBotReply(Long postId, Long botId, Long humanId) {
        String botCountKey = redisKeyService.botCountKey(postId);
        boolean useCooldown = humanId != null;
        String cooldownKey = useCooldown
                ? redisKeyService.botHumanCooldownKey(botId, humanId)
                : "cooldown:unused";
        Duration cooldown = appProperties.getBotHumanCooldown();

        Long result = redisTemplate.execute(
                reserveBotReplyScript,
                List.of(botCountKey, cooldownKey),
                String.valueOf(appProperties.getBotReplyLimit()),
                String.valueOf(cooldown.toSeconds()),
                useCooldown ? "1" : "0"
        );

        if (COOLDOWN_BLOCKED.equals(result)) {
            throw new TooManyRequestsException("Bot %d already interacted with human %d within the cooldown window".formatted(botId, humanId));
        }
        if (HORIZONTAL_CAP_BLOCKED.equals(result)) {
            throw new TooManyRequestsException("Post %d reached the maximum of %d bot replies".formatted(postId, appProperties.getBotReplyLimit()));
        }
        return new BotReplyReservation(postId, botId, humanId, useCooldown);
    }

    public void release(BotReplyReservation reservation) {
        redisTemplate.opsForValue().decrement(redisKeyService.botCountKey(reservation.postId()));
        if (reservation.cooldownReserved()) {
            redisTemplate.delete(redisKeyService.botHumanCooldownKey(reservation.botId(), reservation.humanId()));
        }
    }

    public record BotReplyReservation(Long postId, Long botId, Long humanId, boolean cooldownReserved) {
    }
}
