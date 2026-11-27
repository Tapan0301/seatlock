package com.seatlock.booking.scheduler;

import com.seatlock.booking.client.PaymentClient;
import com.seatlock.booking.client.PaymentResult;
import com.seatlock.booking.client.PaymentUnavailableException;
import com.seatlock.booking.config.SeatLockProperties;
import com.seatlock.booking.entity.Booking;
import com.seatlock.booking.enums.BookingStatus;
import com.seatlock.booking.repository.BookingRepository;
import com.seatlock.booking.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class HoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryScheduler.class);

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final PaymentClient paymentClient;
    private final SeatLockProperties properties;
    private final Clock clock;

    public HoldExpiryScheduler(BookingRepository bookingRepository, BookingService bookingService,
                               PaymentClient paymentClient, SeatLockProperties properties, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.paymentClient = paymentClient;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${seatlock.hold.expiry-check-interval}")
    public void releaseExpiredHolds() {
        Instant cutoff = clock.instant().minus(properties.hold().expiryGrace());
        List<Booking> expired = bookingRepository
                .findTop100ByStatusAndHoldExpiresAtBeforeOrderByHoldExpiresAtAsc(BookingStatus.PENDING, cutoff);

        for (Booking booking : expired) {
            try {
                Optional<PaymentResult> payment =
                        paymentClient.findByIdempotencyKey(PaymentClient.idempotencyKeyFor(booking.getId()));
                if (payment.isEmpty()) {
                    bookingService.expire(booking.getId());
                    log.info("Released expired hold: booking {}, seat {}", booking.getId(), booking.getSeatId());
                } else if (payment.get().isFinal()) {
                    bookingService.settle(booking.getId(), payment.get());
                    log.info("Settled late payment for booking {}: {}", booking.getId(), payment.get().status());
                }

            } catch (PaymentUnavailableException e) {
                log.warn("payment-service unavailable; will retry expired holds on the next sweep");
                return;
            }
        }
    }
}
