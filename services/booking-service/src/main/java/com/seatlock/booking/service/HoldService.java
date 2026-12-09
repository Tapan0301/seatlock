package com.seatlock.booking.service;

import com.seatlock.booking.config.SeatLockProperties;
import com.seatlock.booking.dto.response.BookingResponse;
import com.seatlock.booking.entity.Booking;
import com.seatlock.booking.entity.Event;
import com.seatlock.booking.entity.Seat;
import com.seatlock.booking.exception.IdempotencyKeyReuseException;
import com.seatlock.booking.exception.InvalidBookingStateException;
import com.seatlock.booking.exception.ResourceNotFoundException;
import com.seatlock.booking.exception.SeatUnavailableException;
import com.seatlock.booking.repository.BookingRepository;
import com.seatlock.booking.repository.EventRepository;
import com.seatlock.booking.strategy.SeatAllocationStrategy;
import com.seatlock.booking.util.RequestHasher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class HoldService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final SeatAllocationStrategy allocationStrategy;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;
    private final SeatLockProperties properties;
    private final Clock clock;

    public HoldService(EventRepository eventRepository, BookingRepository bookingRepository,
                       SeatAllocationStrategy allocationStrategy, OutboxService outboxService,
                       TransactionTemplate transactionTemplate, SeatLockProperties properties,
                       Clock clock) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.allocationStrategy = allocationStrategy;
        this.outboxService = outboxService;
        this.transactionTemplate = transactionTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    public BookingResponse hold(String userId, String idempotencyKey, Long eventId, Long seatId) {
        String requestHash = RequestHasher.holdRequest(eventId, seatId);

        Optional<Booking> existing = bookingRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), requestHash, idempotencyKey);
        }

        try {
            Booking booking = transactionTemplate.execute(
                    status -> createHold(userId, idempotencyKey, requestHash, eventId, seatId));
            return BookingResponse.from(booking);
        } catch (DataIntegrityViolationException e) {
            return bookingRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                    .map(booking -> replay(booking, requestHash, idempotencyKey))
                    .orElseThrow(() -> new SeatUnavailableException(seatId));
        }
    }

    private Booking createHold(String userId, String idempotencyKey, String requestHash, Long eventId, Long seatId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " not found"));
        if (!event.isOnSale()) {
            throw new InvalidBookingStateException("Event " + eventId + " is not on sale");
        }

        Seat seat = allocationStrategy.claim(seatId);
        if (!seat.getEventId().equals(eventId)) {
            throw new ResourceNotFoundException("Seat " + seatId + " does not belong to event " + eventId);
        }

        Instant expiresAt = clock.instant().plus(properties.hold().duration());
        Booking booking = bookingRepository.saveAndFlush(
                Booking.hold(eventId, seatId, userId, seat.getPrice(), idempotencyKey, requestHash, expiresAt));
        outboxService.enqueue(booking);
        return booking;
    }

    private BookingResponse replay(Booking booking, String requestHash, String idempotencyKey) {
        if (!booking.sameRequest(requestHash)) {
            throw new IdempotencyKeyReuseException(idempotencyKey);
        }
        return BookingResponse.from(booking);
    }
}
