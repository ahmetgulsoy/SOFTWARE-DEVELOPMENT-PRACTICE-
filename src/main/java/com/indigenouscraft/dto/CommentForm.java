package com.indigenouscraft.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentForm(@NotBlank @Size(max = 1024) String content) {
}
