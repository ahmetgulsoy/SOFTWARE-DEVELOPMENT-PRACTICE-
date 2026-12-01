package com.indigenouscraft.service;

import tools.jackson.databind.JsonNode;
import com.indigenouscraft.dto.GeocodingResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class LocationGeocodingService {

    private final RestClient restClient;
    private final String endpointPath;
    private final ConcurrentMap<String, Optional<GeocodingResult>> cache = new ConcurrentHashMap<>();
    private long nextRequestAt;

    public LocationGeocodingService(@Value("${discovery.geocoding.url:https://nominatim.openstreetmap.org/search}") String endpoint,
                                    @Value("${discovery.geocoding.user-agent:IndigenousCraftPlatform/1.0}") String userAgent) {
        java.net.URI endpointUri = java.net.URI.create(endpoint);
        this.endpointPath = endpointUri.getRawPath();
        this.restClient = RestClient.builder()
                .baseUrl(endpointUri.getScheme() + "://" + endpointUri.getAuthority())
                .defaultHeader("User-Agent", userAgent)
                .defaultHeader("Accept", "application/json").build();
    }

    public Optional<GeocodingResult> geocode(String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isBlank() || normalized.length() > 200) return Optional.empty();
        String key = normalized.toLowerCase(java.util.Locale.ROOT);
        return cache.computeIfAbsent(key, ignored -> fetch(normalized));
    }

    private Optional<GeocodingResult> fetch(String query) {
        waitForRateLimit();
        JsonNode response = restClient.get().uri(builder -> builder
                        .path(endpointPath)
                        .queryParam("q", query).queryParam("format", "jsonv2")
                        .queryParam("limit", 1).build())
                .retrieve().body(JsonNode.class);
        if (response == null || !response.isArray() || response.isEmpty()) return Optional.empty();
        JsonNode place = response.get(0);
        double latitude = place.path("lat").asDouble(Double.NaN);
        double longitude = place.path("lon").asDouble(Double.NaN);
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            return Optional.empty();
        }
        JsonNode box = place.path("boundingbox");
        Double south = box.isArray() && box.size() >= 4 ? parse(box.get(0)) : null;
        Double north = box.isArray() && box.size() >= 4 ? parse(box.get(1)) : null;
        Double west = box.isArray() && box.size() >= 4 ? parse(box.get(2)) : null;
        Double east = box.isArray() && box.size() >= 4 ? parse(box.get(3)) : null;
        return Optional.of(new GeocodingResult(place.path("display_name").asText(query),
                latitude, longitude, south, north, west, east));
    }

    private synchronized void waitForRateLimit() {
        long now = System.nanoTime();
        long waitNanos = nextRequestAt - now;
        if (waitNanos > 0) {
            try {
                long millis = waitNanos / 1_000_000;
                int nanos = (int) (waitNanos % 1_000_000);
                wait(millis, nanos);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Geocoding request interrupted.", exception);
            }
        }
        nextRequestAt = System.nanoTime() + 1_000_000_000L;
    }

    private Double parse(JsonNode value) {
        try {
            double parsed = Double.parseDouble(value.asText());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
