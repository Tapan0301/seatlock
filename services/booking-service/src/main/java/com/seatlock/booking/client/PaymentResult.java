package com.seatlock.booking.client;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResult(Long id, Long bookingId, BigDecimal amount, String status,
                            String providerRef, String failureReason, Instant createdAt) {

    public boolean succeeded() {
        return "SUCCEEDED".equals(status);
    }

    public boolean isFinal() {
        return "SUCCEEDED".equals(status) || "FAILED".equals(status);
    }
}