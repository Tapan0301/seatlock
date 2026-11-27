package com.seatlock.booking.repository;

import com.seatlock.booking.entity.Booking;
import com.seatlock.booking.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByUserIdAndIdempotencyKey(String userId, String idempotencyKey);

    List<Booking> findTop100ByStatusAndHoldExpiresAtBeforeOrderByHoldExpiresAtAsc
            (BookingStatus status, Instant cutoff);

    long countByEventIdAndStatus(Long eventId, BookingStatus status);
}
