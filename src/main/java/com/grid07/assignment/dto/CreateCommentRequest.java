package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @NotNull AuthorType authorType,
        @NotNull Long authorId,
        Long parentCommentId,
        @NotBlank @Size(max = 5_000) String content
) {
}
