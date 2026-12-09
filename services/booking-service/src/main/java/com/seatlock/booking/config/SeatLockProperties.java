package com.seatlock.booking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Set;

@ConfigurationProperties(prefix = "seatlock")
public record SeatLockProperties(Allocation allocation, Hold hold, Outbox outbox, Payment payment) {

    public record Allocation(String strategy, Duration redisLockTtl) {
        private static final Set<String> KNOWN = Set.of("optimistic", "pessimistic", "redis");

        public Allocation {
            if (strategy == null || !KNOWN.contains(strategy)) {
                throw new IllegalArgumentException(
                        "seatlock.allocation.strategy must be one of " + KNOWN + ", was '" + strategy + "'");
            }
        }
    }

    public record Hold(Duration duration, Duration expiryCheckInterval, Duration expiryGrace) { }

    public record Outbox(String topic, Duration relayInterval) { }

    public record Payment(String baseUrl, Duration connectTimeout, Duration readTimeout) { }
}