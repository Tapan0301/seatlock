package com.seatlock.booking.outbox;

import com.seatlock.booking.TestcontainersConfiguration;
import com.seatlock.booking.dto.request.CreateEventRequest;
import com.seatlock.booking.dto.response.BookingResponse;
import com.seatlock.booking.dto.response.EventResponse;
import com.seatlock.booking.entity.OutboxEvent;
import com.seatlock.booking.enums.BookingEventType;
import com.seatlock.booking.repository.OutboxEventRepository;
import com.seatlock.booking.service.EventService;
import com.seatlock.booking.service.HoldService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class OutboxRelayTest {

    @Autowired EventService eventService;
    @Autowired HoldService holdService;
    @Autowired OutboxEventRepository outboxEventRepository;

    @Test
    void aHoldWritesOneOutboxEventAndTheRelayPublishesItToKafka(){
        EventResponse event = eventService.create(new CreateEventRequest("Outbox test",
                "Test Arena",
                Instant.now().plus(30, ChronoUnit.DAYS), "A",
                1, 1, new BigDecimal("100.00")));
        Long seatId = eventService.getSeatMap(event.id()).get(0).id();

        BookingResponse booking = holdService.hold("outbox-user",
                "outbox-key", event.id(), seatId);

        List<OutboxEvent> written = outboxEventRepository.findByBookingIdOrderByIdAsc(booking.id());
        assertThat(written).hasSize(1);
        assertThat(written.get(0).getEventType()).isEqualTo(BookingEventType.BOOKING_HELD);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(outboxEventRepository.findByBookingIdOrderByIdAsc(booking.id()).get(0).
                        getPublishedAt())
                        .isNotNull());
    }
}
