package com.indigenouscraft.service;

import tools.jackson.databind.JsonNode;
import com.indigenouscraft.dto.GeocodingResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class LocationGeocodingService {

    private final RestClient restClient;
    private final RestClient reverseClient;
    private final String endpointPath;
    private final ConcurrentMap<String, List<GeocodingResult>> cache = new ConcurrentHashMap<>();
    private final Map<Coordinates, CachedOrigin> origins = new LinkedHashMap<>(16, 0.75f, true);
    private final ReentrantLock requestLock = new ReentrantLock(true);
    private long nextRequestAt = System.nanoTime();

    public LocationGeocodingService(@Value("${discovery.geocoding.url:https://nominatim.openstreetmap.org/search}") String endpoint,
                                    @Value("${discovery.geocoding.user-agent:IndigenousCraftPlatform/1.0}") String userAgent,
                                    @Value("${craft.origin.reverse-url:}") String reverseUrl) {
        URI endpointUri = URI.create(endpoint);
        this.endpointPath = endpointUri.getRawPath();
        var builder = RestClient.builder()
                .defaultHeader("User-Agent", userAgent)
                .defaultHeader("Accept", "application/json");
        this.restClient = builder.clone()
                .baseUrl(endpointUri.getScheme() + "://" + endpointUri.getAuthority())
                .requestFactory(requestFactory(Duration.ofSeconds(5))).build();
        URI reverseEndpoint = reverseUrl.isBlank() ? endpointUri.resolve("reverse") : URI.create(reverseUrl);
        this.reverseClient = builder.clone().baseUrl(reverseEndpoint.toString())
                .requestFactory(requestFactory(Duration.ofSeconds(2))).build();
    }

    private JdkClientHttpRequestFactory requestFactory(Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(readTimeout);
        return factory;
    }

    public Optional<GeocodingResult> geocode(String query) {
        return geocodeOptions(query).stream().findFirst();
    }

    public List<GeocodingResult> geocodeOptions(String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isBlank() || normalized.length() > 200) return List.of();
        String key = normalized.toLowerCase(java.util.Locale.ROOT);
        return cache.computeIfAbsent(key, ignored -> fetch(normalized));
    }

    private List<GeocodingResult> fetch(String query) {
        JsonNode response = withRequestLock(() -> {
            awaitRateLimit();
            return restClient.get().uri(builder -> builder
                        .path(endpointPath)
                        .queryParam("q", query).queryParam("format", "jsonv2")
                        .queryParam("limit", 5).build())
                    .retrieve().body(JsonNode.class);
        });
        if (response == null || !response.isArray()) return List.of();
        var places = new ArrayList<GeocodingResult>();
        for (JsonNode place : response) {
            parsePlace(place, query).ifPresent(places::add);
        }
        return List.copyOf(places);
    }

    private Optional<GeocodingResult> parsePlace(JsonNode place, String query) {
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

    public Optional<String> reverseGeocode(Double latitude, Double longitude) {
        if (latitude == null || longitude == null || !Double.isFinite(latitude) || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) return Optional.empty();

        // City-level lookup needs only approximate coordinates.
        var coordinates = new Coordinates(Math.round(latitude * 1000), Math.round(longitude * 1000));
        synchronized (origins) {
            var cached = origins.get(coordinates);
            if (cached != null && System.nanoTime() - cached.expiresAt() < 0) return cached.label();
        }
        try {
            return withRequestLock(() -> fetchOrigin(coordinates));
        } catch (IllegalStateException interrupted) {
            return Optional.empty();
        }
    }

    private Optional<String> fetchOrigin(Coordinates coordinates) throws InterruptedException {
        // Another request for the same coordinates may have populated the cache while we waited.
        synchronized (origins) {
            var cached = origins.get(coordinates);
            if (cached != null && System.nanoTime() - cached.expiresAt() < 0) return cached.label();
        }
        Optional<String> label;
        try {
            awaitRateLimit();
            JsonNode place = reverseClient.get().uri(builder -> builder
                            .queryParam("lat", coordinates.latitude() / 1000.0)
                            .queryParam("lon", coordinates.longitude() / 1000.0)
                            .queryParam("format", "jsonv2").queryParam("zoom", 10)
                            .queryParam("addressdetails", 1).queryParam("accept-language", "en").build())
                    .retrieve().body(JsonNode.class);
            label = place == null ? Optional.empty() : originLabel(place.path("address"));
        } catch (RestClientException exception) {
            label = Optional.empty();
        }
        Duration ttl = label.isPresent() ? Duration.ofHours(24) : Duration.ofMinutes(5);
        synchronized (origins) {
            origins.put(coordinates, new CachedOrigin(label, System.nanoTime() + ttl.toNanos()));
            if (origins.size() > 2048) origins.remove(origins.keySet().iterator().next());
        }
        return label;
    }

    private Optional<String> originLabel(JsonNode address) {
        String locality = firstAddressValue(address, "city", "town", "village", "municipality",
                "state", "region", "province", "county", "state_district");
        String country = firstAddressValue(address, "country");
        if (locality.isEmpty()) return country.isEmpty() ? Optional.empty() : Optional.of(country);
        return Optional.of(country.isEmpty() || locality.equalsIgnoreCase(country)
                ? locality : locality + ", " + country);
    }

    private String firstAddressValue(JsonNode address, String... fields) {
        for (String field : fields) {
            JsonNode value = address.path(field);
            if (value.isString() && !value.asText().isBlank()) return value.asText().strip();
        }
        return "";
    }

    private <T> T withRequestLock(GeocodingRequest<T> request) {
        try {
            requestLock.lockInterruptibly();
            try {
                return request.get();
            } finally {
                requestLock.unlock();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Geocoding request interrupted.", exception);
        }
    }

    private void awaitRateLimit() throws InterruptedException {
        long remaining;
        while ((remaining = nextRequestAt - System.nanoTime()) > 0) {
            TimeUnit.NANOSECONDS.sleep(remaining);
        }
        nextRequestAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
    }

    @FunctionalInterface
    private interface GeocodingRequest<T> {
        T get() throws InterruptedException;
    }

    private record Coordinates(long latitude, long longitude) {}

    private record CachedOrigin(Optional<String> label, long expiresAt) {}

    private Double parse(JsonNode value) {
        try {
            double parsed = Double.parseDouble(value.asText());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
