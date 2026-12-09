package com.seatlock.notification.dto;

import com.seatlock.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(Long id, Long bookingId, String type, String message, Instant createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getBookingId(),
                notification.getEventType(), notification.getMessage(), notification.getCreatedAt());
    }
}