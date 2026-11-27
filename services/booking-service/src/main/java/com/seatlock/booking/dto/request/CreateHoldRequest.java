package com.seatlock.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateHoldRequest(
        @NotNull @Positive Long seatId) {
        }
