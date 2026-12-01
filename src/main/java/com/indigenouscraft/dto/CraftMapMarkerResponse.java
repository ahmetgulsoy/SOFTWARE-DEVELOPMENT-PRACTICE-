package com.indigenouscraft.dto;

public record CraftMapMarkerResponse(
        Long craftId,
        String title,
        String imageUrl,
        Double latitude,
        Double longitude) {
}
