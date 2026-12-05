package com.indigenouscraft.dto;

import jakarta.validation.constraints.Size;

public record PropertyOptionRequest(
        @Size(max = 80) String value,
        @Size(max = 300) String description,
        @Size(max = 7) String colorHex) {
}
