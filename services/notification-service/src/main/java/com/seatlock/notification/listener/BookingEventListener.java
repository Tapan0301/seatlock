package com.seatlock.notification.listener;

import com.seatlock.notification.messaging.BookingEvent;
import com.seatlock.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class BookingEventListener {

    private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);

    private final NotificationService notificationService;
    private final JsonMapper jsonMapper;

    public BookingEventListener(NotificationService notificationService, JsonMapper jsonMapper) {
        this.notificationService = notificationService;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "${seatlock.kafka.topic}")
    public void onMessage(String payload) {
        BookingEvent event;
        try {
            event = jsonMapper.readValue(payload, BookingEvent.class);
        } catch (JacksonException e) {
            log.error("Skipping a message that is not a valid booking event: {}", payload, e);
            return;
        }
        if (event.id() == null || event.type() == null || event.bookingId() == null || event.userId() == null) {
            log.error("Skipping a booking event with missing fields: {}", payload);
            return;
        }
        try {
            notificationService.handle(event);
        } catch (DataIntegrityViolationException e) {
            log.info("Event {} was already stored by another delivery; ignored", event.id());
        }
    }
}