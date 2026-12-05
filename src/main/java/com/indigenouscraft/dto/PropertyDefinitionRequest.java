package com.indigenouscraft.dto;

import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PropertyDefinitionRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull AttributeType type,
        @NotNull ApplicableLevel applicableLevel,
        Boolean common,
        Boolean multiSelect,
        Boolean allowOther,
        List<Long> categoryIds,
        List<Long> unitIds,
        List<@Valid PropertyOptionRequest> options) {
}
