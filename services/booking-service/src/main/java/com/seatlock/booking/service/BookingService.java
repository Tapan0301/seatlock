package com.seatlock.booking.service;

import com.seatlock.booking.client.PaymentClient;
import com.seatlock.booking.client.PaymentResult;
import com.seatlock.booking.client.PaymentUnavailableException;
import com.seatlock.booking.dto.response.BookingResponse;
import com.seatlock.booking.entity.Booking;
import com.seatlock.booking.entity.Seat;
import com.seatlock.booking.enums.BookingStatus;
import com.seatlock.booking.exception.HoldExpiredException;
import com.seatlock.booking.exception.InvalidBookingStateException;
import com.seatlock.booking.exception.ResourceNotFoundException;
import com.seatlock.booking.repository.BookingRepository;
import com.seatlock.booking.repository.SeatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final PaymentClient paymentClient;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, SeatRepository seatRepository,
                          PaymentClient paymentClient, OutboxService outboxService,
                          TransactionTemplate transactionTemplate, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.seatRepository = seatRepository;
        this.paymentClient = paymentClient;
        this.outboxService = outboxService;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public BookingResponse get(Long bookingId, String userId) {
        return BookingResponse.from(loadOwned(bookingId, userId));
    }

    public BookingResponse confirm(Long bookingId, String userId) {
        Booking booking = loadOwned(bookingId, userId);
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            return BookingResponse.from(booking);
        }
        if (!booking.isPending()) {
            throw new InvalidBookingStateException("Booking " + bookingId +
                    " is " + booking.getStatus());
        }
        if (booking.isExpired(clock.instant())) {
            throw new HoldExpiredException(bookingId);
        }

        PaymentResult payment;
        try {
            payment = paymentClient.charge(booking.getId(), booking.getAmount());
        } catch (PaymentUnavailableException e) {
            log.warn("Payment for booking {} is unresolved; the expiry sweep " +
                    "will settle it", bookingId, e);
            return BookingResponse.from(booking);
        }
        return BookingResponse.from(settle(bookingId, payment));
    }

    public BookingResponse cancel(Long bookingId, String userId) {
        Booking booking = loadOwned(bookingId, userId);
        if (booking.getStatus() == BookingStatus.RELEASED) {
            return BookingResponse.from(booking);
        }
        if (!booking.isPending()) {
            throw new InvalidBookingStateException("Booking " + bookingId +
                    " is " + booking.getStatus());
        }
        return BookingResponse.from(apply(bookingId, (b, seat) -> {
            b.release("CANCELLED_BY_USER");
            seat.release();
        }));
    }

    public Booking settle(Long bookingId, PaymentResult payment) {
        return apply(bookingId, (booking, seat) -> {
            if (payment.succeeded()) {
                booking.confirm(payment.providerRef());
                seat.book();
            } else {
                booking.fail(payment.failureReason());
                seat.release();
            }
        });
    }

    public Booking expire(Long bookingId) {
        return apply(bookingId, (booking, seat) -> {
            booking.release("HOLD_EXPIRED");
            seat.release();
        });
    }

    private Booking apply(Long bookingId, BookingChange change) {
        try {
            return transactionTemplate.execute(status -> {
                Booking booking = bookingRepository.findById(bookingId)
                        .orElseThrow(() -> new ResourceNotFoundException("Booking " + bookingId +
                                " not found"));
                if (!booking.isPending()) {
                    return booking;
                }
                Seat seat = seatRepository.findById(booking.getSeatId())
                        .orElseThrow(() -> new IllegalStateException("Seat " + booking.getSeatId() +
                                " missing"));
                change.apply(booking, seat);
                outboxService.enqueue(booking);
                return booking;
            });
        } catch (OptimisticLockingFailureException e) {
            log.info("Booking {} was settled concurrently; returning the stored outcome", bookingId);
            return bookingRepository.findById(bookingId).orElseThrow();
        }
    }

    private Booking loadOwned(Long bookingId, String userId) {
        return bookingRepository.findById(bookingId)
                .filter(booking -> booking.belongsTo(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + bookingId +
                        " not found"));
    }

    @FunctionalInterface
    private interface BookingChange {
        void apply(Booking booking, Seat seat);
    }
}