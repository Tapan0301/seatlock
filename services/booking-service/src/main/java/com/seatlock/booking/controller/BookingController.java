package com.seatlock.booking.controller;

import com.seatlock.booking.dto.response.BookingResponse;
import com.seatlock.booking.enums.BookingStatus;
import com.seatlock.booking.service.BookingService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/{bookingId}")
    public BookingResponse get(@PathVariable Long bookingId, @RequestHeader("X-User-Id") @NotBlank String userId) {
        return bookingService.get(bookingId, userId);
    }

    @PostMapping("/{bookingId}/confirm")
    public ResponseEntity<BookingResponse> confirm(@PathVariable Long bookingId,
                                                   @RequestHeader("X-User-Id") @NotBlank String userId) {
        BookingResponse booking = bookingService.confirm(bookingId, userId);
        HttpStatus status = booking.status() == BookingStatus.PENDING ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(booking);
    }

    @DeleteMapping("/{bookingId}")
    public BookingResponse cancel(@PathVariable Long bookingId, @RequestHeader("X-User-Id") @NotBlank String userId) {
        return bookingService.cancel(bookingId, userId);
    }
}
