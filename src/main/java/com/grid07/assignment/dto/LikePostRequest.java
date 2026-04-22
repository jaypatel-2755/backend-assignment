package com.grid07.assignment.dto;

import jakarta.validation.constraints.NotNull;

public record LikePostRequest(
        @NotNull Long userId
) {
}
