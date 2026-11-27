package com.seatlock.booking.client;

import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class PaymentClient {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;

    public PaymentClient(RestClient paymentRestClient, CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.restClient = paymentRestClient;
        this.circuitBreaker = circuitBreakerFactory.create("payment");
    }

    public static String idempotencyKeyFor(Long bookingId) {
        return "booking-" + bookingId;
    }

    public PaymentResult charge(Long bookingId, BigDecimal amount) {
        return circuitBreaker.run(
                () -> restClient.post()
                        .uri("/api/v1/payments")
                        .header("Idempotency-Key", idempotencyKeyFor(bookingId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new PaymentRequest(bookingId, amount))
                        .retrieve()
                        .body(PaymentResult.class),
                error -> {
                    throw new PaymentUnavailableException("Payment for booking " + bookingId + " did not complete", error);
                });
    }

    public Optional<PaymentResult> findByIdempotencyKey(String idempotencyKey) {
        return circuitBreaker.run(
                () -> {
                    try {
                        return Optional.ofNullable(restClient.get()
                                .uri(uri -> uri.path("/api/v1/payments").queryParam("idempotencyKey", idempotencyKey).build())
                                .retrieve()
                                .body(PaymentResult.class));
                    } catch (HttpClientErrorException.NotFound e) {
                        return Optional.empty();
                    }
                },
                error -> {
                    throw new PaymentUnavailableException("Could not look up payment " + idempotencyKey, error);
                });
    }
}
