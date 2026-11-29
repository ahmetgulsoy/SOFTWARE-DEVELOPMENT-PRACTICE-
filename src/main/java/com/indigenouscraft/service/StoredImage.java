package com.indigenouscraft.service;

public record StoredImage(
        String storageKey,
        String imageUrl,
        String contentType,
        long sizeBytes
) {
}