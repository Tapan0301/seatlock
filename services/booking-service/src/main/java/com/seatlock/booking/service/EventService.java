package com.seatlock.booking.service;

import com.seatlock.booking.dto.request.CreateEventRequest;
import com.seatlock.booking.dto.response.EventResponse;
import com.seatlock.booking.dto.response.SeatResponse;
import com.seatlock.booking.entity.Event;
import com.seatlock.booking.entity.Seat;
import com.seatlock.booking.exception.ResourceNotFoundException;
import com.seatlock.booking.repository.EventRepository;
import com.seatlock.booking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;

    public EventService(EventRepository eventRepository, SeatRepository seatRepository) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional
    public EventResponse create(CreateEventRequest request) {
        Event event = eventRepository.save(new Event(request.name(), request.venue(), request.startsAt(),
                request.rows() * request.seatsPerRow()));

        List<Seat> seats = new ArrayList<>();
        for (int row = 0; row < request.rows(); row++) {
            String rowLabel = String.valueOf((char) ('A' + row));
            for (int number = 1; number <= request.seatsPerRow(); number++) {
                seats.add(new Seat(event.getId(), request.section(), rowLabel, number, request.price()));
            }
        }
        seatRepository.saveAll(seats);
        return EventResponse.from(event);
    }

    @Transactional(readOnly = true)
    public List<SeatResponse> getSeatMap(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event " + eventId + " not found");
        }
        return seatRepository.findByEventIdOrderBySectionAscRowLabelAscSeatNumberAsc(eventId).stream()
                .map(SeatResponse::from)
                .toList();
    }
}
