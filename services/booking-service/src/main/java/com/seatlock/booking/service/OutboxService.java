package com.seatlock.booking.service;

import com.seatlock.booking.entity.Booking;
import com.seatlock.booking.entity.OutboxEvent;
import com.seatlock.booking.enums.BookingEventType;
import com.seatlock.booking.messaging.BookingEvent;
import com.seatlock.booking.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public OutboxService(OutboxEventRepository outboxEventRepository, JsonMapper jsonMapper, Clock clock) {
        this.outboxEventRepository = outboxEventRepository;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }


    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Booking booking) {
        BookingEventType type = BookingEventType.forStatus(booking.getStatus());
        String uid = UUID.randomUUID().toString();
        Instant now = clock.instant();

        BookingEvent event = new BookingEvent(uid, type, now, booking.getId(), booking.getEventId(),
                booking.getSeatId(), booking.getUserId(), booking.getAmount(),
                booking.getPaymentRef(), booking.getFailureReason());

        outboxEventRepository.save(
                new OutboxEvent(uid, type, booking.getId(), jsonMapper.writeValueAsString(event), now));
    }
}
