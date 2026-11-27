package com.seatlock.booking.controller;

import com.seatlock.booking.dto.request.CreateEventRequest;
import com.seatlock.booking.dto.response.EventResponse;
import com.seatlock.booking.dto.response.SeatResponse;
import com.seatlock.booking.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping("/admin/events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.create(request);
    }

    @GetMapping("/events/{eventId}/seats")
    public List<SeatResponse> seatMap(@PathVariable Long eventId) {
        return eventService.getSeatMap(eventId);
    }
}
