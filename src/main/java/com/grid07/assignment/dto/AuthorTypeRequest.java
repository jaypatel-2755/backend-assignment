package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import jakarta.validation.constraints.NotNull;

public record AuthorTypeRequest(
        @NotNull AuthorType authorType,
        @NotNull Long authorId
) {
}
