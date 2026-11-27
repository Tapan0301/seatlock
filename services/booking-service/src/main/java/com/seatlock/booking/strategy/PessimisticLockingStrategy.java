package com.seatlock.booking.strategy;

import com.seatlock.booking.entity.Seat;
import com.seatlock.booking.exception.ResourceNotFoundException;
import com.seatlock.booking.repository.SeatRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "seatlock.allocation.strategy", havingValue = "pessimistic")
public class PessimisticLockingStrategy implements SeatAllocationStrategy{
    private final SeatRepository seatRepository;

    public PessimisticLockingStrategy(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    @Override
    public Seat claim(Long seatId){
        Seat seat = seatRepository.findByIdForUpdate(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat " + seatId + " not found"));
        seat.hold();
        return seat;
    }
}
