package com.indigenouscraft.dto;

import java.util.List;

public record CraftMapResponse(
        List<CraftMapMarkerResponse> markers,
        long totalCount,
        boolean limitExceeded) {
}
