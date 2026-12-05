package com.indigenouscraft.service;

import com.indigenouscraft.dto.GeocodingResult;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class LocationGeocodingServiceTest {
    @Test
    void resolvesAndCachesCityRegionAndUnavailableResults() throws Exception {
        var requests = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/reverse", exchange -> {
            requests.incrementAndGet();
            String query = exchange.getRequestURI().getRawQuery();
            String payload = query.contains("lat=41.008&")
                    ? """
                      {"address":{"city":"Istanbul","state":"Istanbul Province","country":"Türkiye"}}
                      """
                    : query.contains("lat=47.0&")
                    ? """
                      {"address":{"region":"Töv Province","country":"Mongolia"}}
                      """
                    : "";
            byte[] body = payload.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(body.length == 0 ? 503 : 200, body.length == 0 ? -1 : body.length);
            try (exchange) {
                if (body.length > 0) exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var service = localService(server);
            assertThat(service.reverseGeocode(null, 29.0)).isEmpty();
            assertThat(service.reverseGeocode(95.0, 29.0)).isEmpty();
            assertThat(requests.get()).isZero();
            assertThat(service.reverseGeocode(41.0082, 28.9784)).contains("Istanbul, Türkiye");
            assertThat(service.reverseGeocode(41.0083, 28.9783)).contains("Istanbul, Türkiye");
            assertThat(service.reverseGeocode(47.0, 107.0)).contains("Töv Province, Mongolia");
            assertThat(service.reverseGeocode(0.0, 0.0)).isEmpty();
            assertThat(service.reverseGeocode(0.0, 0.0)).isEmpty();
            assertThat(requests.get()).isEqualTo(3);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void concurrentForwardAndReverseRequestsShareOneRateLimit() throws Exception {
        var arrivals = new ArrayList<Long>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            synchronized (arrivals) {
                arrivals.add(System.nanoTime());
            }
            String json = exchange.getRequestURI().getPath().equals("/search")
                    ? """
                      [{"display_name":"Istanbul","lat":"41.0","lon":"29.0","boundingbox":["40","42","28","30"]},
                       {"display_name":"Istanbul Province","lat":"41.1","lon":"29.1"}]
                      """
                    : """
                      {"address":{"city":"Istanbul","country":"Türkiye"}}
                      """;
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (exchange) {
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try (var threads = Executors.newFixedThreadPool(3)) {
            var service = localService(server);
            var start = new CountDownLatch(1);
            var forward = threads.submit(() -> {
                start.await();
                return service.geocode("Istanbul");
            });
            var reverse = threads.submit(() -> {
                start.await();
                return service.reverseGeocode(41.0, 29.0);
            });
            var duplicate = threads.submit(() -> {
                start.await();
                return service.reverseGeocode(41.0001, 29.0);
            });
            start.countDown();
            assertThat(forward.get(8, TimeUnit.SECONDS)).contains(
                    new GeocodingResult("Istanbul", 41, 29, 40.0, 42.0, 28.0, 30.0));
            assertThat(reverse.get(8, TimeUnit.SECONDS)).contains("Istanbul, Türkiye");
            assertThat(duplicate.get(8, TimeUnit.SECONDS)).contains("Istanbul, Türkiye");
            assertThat(service.geocodeOptions(" istanbul ")).extracting(GeocodingResult::displayName)
                    .containsExactly("Istanbul", "Istanbul Province");
            synchronized (arrivals) {
                assertThat(arrivals).hasSize(2);
                assertThat(Duration.ofNanos(arrivals.get(1) - arrivals.get(0))).isGreaterThan(Duration.ofMillis(850));
            }
        } finally {
            server.stop(0);
        }
    }

    private LocationGeocodingService localService(HttpServer server) {
        return new LocationGeocodingService("http://127.0.0.1:" + server.getAddress().getPort() + "/search",
                "CraftTest/1.0", "");
    }
}
