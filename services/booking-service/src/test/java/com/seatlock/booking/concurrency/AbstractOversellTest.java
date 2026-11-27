package com.seatlock.booking.concurrency;

import com.seatlock.booking.dto.request.CreateEventRequest;
import com.seatlock.booking.dto.response.EventResponse;
import com.seatlock.booking.dto.response.SeatResponse;
import com.seatlock.booking.enums.BookingStatus;
import com.seatlock.booking.enums.SeatStatus;
import com.seatlock.booking.exception.SeatUnavailableException;
import com.seatlock.booking.repository.BookingRepository;
import com.seatlock.booking.repository.SeatRepository;
import com.seatlock.booking.service.EventService;
import com.seatlock.booking.service.HoldService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;


abstract class AbstractOversellTest {

    private static final int SEATS = 10;
    private static final int USERS = 200;

    @Autowired EventService eventService;
    @Autowired HoldService holdService;
    @Autowired BookingRepository bookingRepository;
    @Autowired SeatRepository seatRepository;

    @Test
    void twoHundredUsersRacingForTenSeatsGetExactlyTenHolds() throws Exception {
        EventResponse event = eventService.create(new CreateEventRequest("Oversell test", "Test Arena",
                Instant.now().plus(30, ChronoUnit.DAYS), "A", 1, SEATS, new BigDecimal("100.00")));
        List<Long> seatIds = eventService.getSeatMap(event.id()).stream().map(SeatResponse::id).toList();

        ExecutorService pool = Executors.newFixedThreadPool(64);
        CountDownLatch startingGun = new CountDownLatch(1);
        AtomicInteger won = new AtomicInteger();
        AtomicInteger lost = new AtomicInteger();
        List<Future<?>> attempts = new ArrayList<>();

        for (int i = 0; i < USERS; i++) {
            String userId = "user-" + i;
            Long seatId = seatIds.get(i % SEATS);
            attempts.add(pool.submit(() -> {
                startingGun.await();
                try {
                    holdService.hold(userId, "key-" + userId, event.id(), seatId);
                    won.incrementAndGet();
                } catch (SeatUnavailableException e) {
                    lost.incrementAndGet();
                }
                return null;
            }));
        }
        startingGun.countDown();
        for (Future<?> attempt : attempts) {
            attempt.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(won.get()).isEqualTo(SEATS);
        assertThat(lost.get()).isEqualTo(USERS - SEATS);
        assertThat(bookingRepository.countByEventIdAndStatus(event.id(), BookingStatus.PENDING)).isEqualTo(SEATS);
        assertThat(seatRepository.countByEventIdAndStatus(event.id(), SeatStatus.HELD)).isEqualTo(SEATS);
    }
}
