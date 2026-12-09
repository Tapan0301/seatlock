package com.seatlock.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "seatlock.gateway.rate-limit.replenish-rate=1",    // a tiny bucket, so the 429 test
        "seatlock.gateway.rate-limit.burst-capacity=2"})   // does not depend on how fast the PC is
@Import(TestcontainersConfiguration.class)
class GatewayAccessTest {

    /** Stands in for booking-service: answers 200 [] to every request. */
    private static final HttpServer FAKE_BOOKING = startFakeBooking();

    @Value("${local.server.port}")
    int port;

    WebTestClient client;

    @DynamicPropertySource
    static void routeToTheFake(DynamicPropertyRegistry registry) {
        registry.add("seatlock.gateway.booking-url",
                () -> "http://localhost:" + FAKE_BOOKING.getAddress().getPort());
    }

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @AfterAll
    static void stopFake() {
        FAKE_BOOKING.stop(0);
    }

    @Test
    void aRequestWithUserIdIsRoutedAndGetsARequestId() {
        client.get().uri("/api/v1/events/1/seats").header("X-User-Id", "alice")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Request-Id");
    }

    @Test
    void aRequestWithoutUserIdIsRejected() {
        client.get().uri("/api/v1/events/1/seats")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.code").isEqualTo("USER_ID_REQUIRED");
    }

    @Test
    void adminEndpointsNeedTheAdminKey() {
        client.post().uri("/api/v1/admin/events")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("ADMIN_KEY_REQUIRED");

        client.post().uri("/api/v1/admin/events").header("X-Admin-Key", "local-dev-admin-key")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void paymentServiceIsNotReachableThroughTheGateway() {
        client.get().uri("/api/v1/payments/1").header("X-User-Id", "alice")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void oneUserSendingTooManyRequestsGets429() {
        int limited = 0;
        for (int i = 0; i < 20; i++) {
            int status = client.get().uri("/api/v1/events/1/seats").header("X-User-Id", "flood-user")
                    .exchange()
                    .returnResult(String.class)
                    .getStatus().value();
            if (status == 429) {
                limited++;
            }
        }
        assertThat(limited).isGreaterThan(0);   // the test bucket holds 2; 20 quick requests must overflow it
    }

    private static HttpServer startFakeBooking() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/", exchange -> {
                byte[] body = "[]".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}