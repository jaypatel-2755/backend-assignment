package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import java.time.Instant;

public record CommentResponse(
        Long id,
        Long postId,
        Long parentCommentId,
        AuthorType authorType,
        Long authorId,
        String authorName,
        String content,
        int depthLevel,
        Instant createdAt,
        Long viralityScore
) {
}
