package com.indigenouscraft.dto;

public record GeocodingResult(
        String displayName,
        double latitude,
        double longitude,
        Double south,
        Double north,
        Double west,
        Double east) {
}
