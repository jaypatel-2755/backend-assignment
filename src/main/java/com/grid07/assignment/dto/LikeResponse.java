package com.grid07.assignment.dto;

public record LikeResponse(
        Long postId,
        Long userId,
        Long viralityScore
) {
}
