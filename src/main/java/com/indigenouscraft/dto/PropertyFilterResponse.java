package com.indigenouscraft.dto;

import java.util.List;

public record PropertyFilterResponse(Long id, String name, String type,
                                     boolean unitBased, List<UnitResponse> units) {
    public record UnitResponse(Long id, String name, String symbol) {}
}
