package com.indigenouscraft.dto;

import jakarta.validation.constraints.NotBlank;

public record BackstoryRequest(@NotBlank(message = "Enter a backstory.") String content) {
}
