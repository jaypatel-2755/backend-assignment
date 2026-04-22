package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @NotNull AuthorType authorType,
        @NotNull Long authorId,
        @NotBlank @Size(max = 5_000) String content
) {
}
