package com.seatlock.booking.strategy;

import com.seatlock.booking.entity.Seat;
import com.seatlock.booking.exception.ResourceNotFoundException;
import com.seatlock.booking.exception.SeatUnavailableException;
import com.seatlock.booking.repository.SeatRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "seatlock.allocation.strategy", havingValue = "optimistic",
        matchIfMissing = true)
public class OptimisticLockingStrategy implements SeatAllocationStrategy{

    private final SeatRepository seatRepository;

    public OptimisticLockingStrategy(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    @Override
    public Seat claim(Long seatId){
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat " + seatId + " not found"));
        seat.hold();
        try{
            return seatRepository.saveAndFlush(seat);
        } catch(OptimisticLockingFailureException e){
            throw new SeatUnavailableException(seatId);
        }
    }
}
