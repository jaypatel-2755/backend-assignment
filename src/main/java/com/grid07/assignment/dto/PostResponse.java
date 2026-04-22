package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import java.time.Instant;

public record PostResponse(
        Long id,
        AuthorType authorType,
        Long authorId,
        String authorName,
        String content,
        Instant createdAt,
        Long viralityScore
) {
}
