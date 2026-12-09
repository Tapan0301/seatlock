package com.seatlock.notification.service;

import com.seatlock.notification.entity.Notification;
import com.seatlock.notification.messaging.BookingEvent;
import com.seatlock.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void handle(BookingEvent event) {
        if (notificationRepository.existsByEventUid(event.id())) {
            log.info("Duplicate event {} ignored", event.id());
            return;
        }
        String message = messageFor(event);
        notificationRepository.save(
                new Notification(event.id(), event.type(), event.bookingId(), event.userId(), message));
        log.info("EMAIL to {}: {}", event.userId(), message);   // stands in for a real e-mail / SMS
    }

    @Transactional(readOnly = true)
    public List<Notification> latestFor(String userId) {
        return notificationRepository.findTop50ByUserIdOrderByIdDesc(userId);
    }

    private String messageFor(BookingEvent event) {
        return switch (event.type()) {
            case "BOOKING_HELD" -> "Seat " + event.seatId() + " is held for you (booking " + event.bookingId()
                    + "). Complete the payment before the hold expires.";
            case "BOOKING_CONFIRMED" -> "Booking " + event.bookingId() + " is confirmed. Payment reference: "
                    + event.paymentRef() + ".";
            case "BOOKING_FAILED" -> "Payment for booking " + event.bookingId() + " failed (" + event.reason()
                    + "). The seat has been released.";
            case "BOOKING_RELEASED" -> "Booking " + event.bookingId() + " was released (" + event.reason() + ").";
            default -> "Booking " + event.bookingId() + " changed: " + event.type();
        };
    }
}