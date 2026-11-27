package com.seatlock.booking.dto.response;

import com.seatlock.booking.entity.Event;
import com.seatlock.booking.enums.EventStatus;

import java.time.Instant;

public record EventResponse(
    Long id, String name, String venue, Instant startsAt, int totalSeats, EventStatus status) {

    public static EventResponse from(Event event){
        return new EventResponse(event.getId(), event.getName(), event.getVenue(), event.getStartsAt(),
                event.getTotalSeats(), event.getStatus());
    }
}
