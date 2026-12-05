package com.indigenouscraft.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MetadataRequestForm(@NotBlank @Size(max = 255) String proposedName, @NotBlank String description) {
}
