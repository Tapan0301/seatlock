package com.seatlock.booking.strategy;

import com.seatlock.booking.entity.Seat;

public interface SeatAllocationStrategy {
    Seat claim(Long seatId);
}
