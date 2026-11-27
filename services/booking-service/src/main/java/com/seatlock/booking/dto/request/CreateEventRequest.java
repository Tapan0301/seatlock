package com.seatlock.booking.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateEventRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 200) String venue,
        @NotNull @Future Instant startsAt,
        @NotBlank @Size(max = 20) String section,
        @Min(1) @Max(26) int rows,
        @Min(1) @Max(100) int seatsPerRow,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price
        ) {
        }
