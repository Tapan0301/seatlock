package com.seatlock.booking.repository;

import com.seatlock.booking.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxEventRepository extends
        JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop100ByPublishedAtIsNullOrderByIdAsc();

    List<OutboxEvent> findByBookingIdOrderByIdAsc(Long bookingId);
}