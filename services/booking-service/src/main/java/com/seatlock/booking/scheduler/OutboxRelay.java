package com.seatlock.booking.scheduler;

import com.seatlock.booking.config.SeatLockProperties;
import com.seatlock.booking.entity.OutboxEvent;
import com.seatlock.booking.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxRelay {

    private static final Logger log  = LoggerFactory.getLogger(OutboxRelay.class);
    private static final long SEND_TIMEOUT_SECONDS = 15;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;
    private final Clock clock;

    public OutboxRelay(OutboxEventRepository outboxEventRepository, KafkaTemplate<String, String> kafkaTemplate,
                       SeatLockProperties properties, Clock clock) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = properties.outbox().topic();
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${seatlock.outbox.relay-interval}")
    public void publishPending() {
        List<OutboxEvent> pending = outboxEventRepository.findTop100ByPublishedAtIsNullOrderByIdAsc();

        for (OutboxEvent event : pending) {
            String key = String.valueOf(event.getBookingId());
            try {
                kafkaTemplate.send(topic, key, event.getPayload()).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException e) {
                log.warn("Kafka did not accept event {}; it stays in the outbox for the next run: {}",
                        event.getEventUid(), e.toString());
                return;
            }
            event.markPublished(clock.instant());
            outboxEventRepository.save(event);
            log.info("Published {} for booking {}", event.getEventType(), event.getBookingId());
        }
    }
}
