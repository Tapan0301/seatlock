package com.seatlock.booking.dto.response;

import com.seatlock.booking.entity.Booking;
import com.seatlock.booking.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
    Long id,
    Long eventId,
    Long seatId,
    BookingStatus status,
    BigDecimal amount,
    Instant holdExpiresAt,
    String paymentRef,
    String failureReason,
    Instant createdAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.getId(), booking.getEventId(), booking.getSeatId(),
                booking.getStatus(), booking.getAmount(), booking.getHoldExpiresAt(),
                booking.getPaymentRef(), booking.getFailureReason(), booking.getCreatedAt());
    }
}
