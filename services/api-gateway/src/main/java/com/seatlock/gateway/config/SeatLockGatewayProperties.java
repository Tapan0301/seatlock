package com.seatlock.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "seatlock.gateway")
public record SeatLockGatewayProperties(String adminKey, String bookingUrl, String notificationUrl,
                                        RateLimit rateLimit) {

    public SeatLockGatewayProperties {
        if (adminKey == null || adminKey.isBlank()) {
            throw new IllegalArgumentException("seatlock.gateway.admin-key must be set");
        }
    }

    public record RateLimit(int replenishRate, int burstCapacity) {

        public RateLimit {
            if (replenishRate < 1 || burstCapacity < replenishRate) {
                throw new IllegalArgumentException(
                        "seatlock.gateway.rate-limit: replenish-rate must be >= 1 and burst-capacity >= replenish-rate");
            }
        }
    }
}