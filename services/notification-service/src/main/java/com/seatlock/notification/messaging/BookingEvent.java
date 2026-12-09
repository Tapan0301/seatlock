package com.seatlock.notification.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingEvent(
        String id,
        String type,
        Instant occurredAt,
        Long bookingId,
        Long eventId,
        Long seatId,
        String userId,
        BigDecimal amount,
        String paymentRef,
        String reason
) { }