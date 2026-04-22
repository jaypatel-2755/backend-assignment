package com.grid07.assignment.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class ViralityService {

    public static final long BOT_REPLY_POINTS = 1;
    public static final long HUMAN_LIKE_POINTS = 20;
    public static final long HUMAN_COMMENT_POINTS = 50;

    private final RedisTemplate<String, String> redisTemplate;
    private final RedisKeyService redisKeyService;

    public ViralityService(RedisTemplate<String, String> redisTemplate, RedisKeyService redisKeyService) {
        this.redisTemplate = redisTemplate;
        this.redisKeyService = redisKeyService;
    }

    public Long incrementForBotReply(Long postId) {
        return increment(postId, BOT_REPLY_POINTS);
    }

    public Long incrementForHumanLike(Long postId) {
        return increment(postId, HUMAN_LIKE_POINTS);
    }

    public Long incrementForHumanComment(Long postId) {
        return increment(postId, HUMAN_COMMENT_POINTS);
    }

    public Long currentScore(Long postId) {
        String value = redisTemplate.opsForValue().get(redisKeyService.viralityScoreKey(postId));
        return value == null ? 0L : Long.parseLong(value);
    }

    private Long increment(Long postId, long points) {
        return redisTemplate.opsForValue().increment(redisKeyService.viralityScoreKey(postId), points);
    }
}
