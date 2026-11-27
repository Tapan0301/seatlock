package com.seatlock.booking.controller;

import com.seatlock.booking.dto.request.CreateHoldRequest;
import com.seatlock.booking.dto.response.BookingResponse;
import com.seatlock.booking.service.HoldService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events/{eventId}/holds")
public class HoldController {

    private final HoldService holdService;

    public HoldController(HoldService holdService) {
        this.holdService = holdService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse hold(@PathVariable Long eventId,
                                @RequestHeader("X-User-Id") @NotBlank @Size(max = 64) String userId,
                                @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 64) String idempotencyKey,
                                @Valid @RequestBody CreateHoldRequest request) {
        return holdService.hold(userId, idempotencyKey, eventId, request.seatId());
    }
}
