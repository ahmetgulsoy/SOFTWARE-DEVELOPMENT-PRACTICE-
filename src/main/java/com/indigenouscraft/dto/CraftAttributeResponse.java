
package com.indigenouscraft.dto;

import java.util.List;

public record CraftAttributeResponse(
        Long id,
        String name,
        String type,
        boolean multiSelect,
        boolean allowOther,
        List<OptionResponse> options,
        List<UnitResponse> units
) {

    public record OptionResponse(
            Long id,
            String value,
            String description,
            String colorHex
    ) {}

    public record UnitResponse(
            Long id,
            String name,
            String symbol
    ) {}
}
