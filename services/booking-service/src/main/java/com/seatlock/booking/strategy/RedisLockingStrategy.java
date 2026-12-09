package com.seatlock.booking.strategy;

import com.seatlock.booking.config.SeatLockProperties;
import com.seatlock.booking.entity.Seat;
import com.seatlock.booking.exception.ResourceNotFoundException;
import com.seatlock.booking.exception.SeatUnavailableException;
import com.seatlock.booking.repository.SeatRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "seatlock.allocation.strategy", havingValue = "redis")
public class RedisLockingStrategy implements SeatAllocationStrategy {

    /** Delete the lock only if we still own it (compare-and-delete in one atomic step). */
    private static final DefaultRedisScript<Long> RELEASE_IF_OWNER = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redis;
    private final SeatRepository seatRepository;
    private final Duration lockTtl;

    public RedisLockingStrategy(StringRedisTemplate redis, SeatRepository seatRepository,
                                SeatLockProperties properties) {
        this.redis = redis;
        this.seatRepository = seatRepository;
        this.lockTtl = properties.allocation().redisLockTtl();
    }

    @Override
    public Seat claim(Long seatId) {
        String key = "lock:seat:" + seatId;
        String token = UUID.randomUUID().toString();

        Boolean acquired = redis.opsForValue().setIfAbsent(key, token, lockTtl);   // SET key token NX PX ttl
        if (!Boolean.TRUE.equals(acquired)) {
            throw new SeatUnavailableException(seatId);   // someone else is booking this seat right now
        }
        // Release only after commit/rollback, so the next request reads the committed seat state.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                redis.execute(RELEASE_IF_OWNER, List.of(key), token);
            }
        });

        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat " + seatId + " not found"));
        seat.hold();
        try {
            return seatRepository.saveAndFlush(seat);
        } catch (OptimisticLockingFailureException e) {
            // Our transaction took its MySQL snapshot before we won the Redis lock, so we may have read a seat
            // that someone else has since committed. @Version caught it: the seat is taken.
            throw new SeatUnavailableException(seatId);
        }
    }
}
