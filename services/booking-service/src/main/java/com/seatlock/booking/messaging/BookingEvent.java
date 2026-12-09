package com.seatlock.booking.messaging;

import com.seatlock.booking.enums.BookingEventType;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingEvent(
        String id,
        BookingEventType type,
        Instant occurredAt,
        Long bookingId,
        Long eventId,
        Long seatId,
        String userId,
        BigDecimal amount,
        String paymentRef,
        String reason
) { }
