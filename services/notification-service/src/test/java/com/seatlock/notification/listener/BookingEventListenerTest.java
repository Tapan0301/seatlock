package com.seatlock.notification.listener;

import com.seatlock.notification.TestcontainersConfiguration;
import com.seatlock.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BookingEventListenerTest {

    private static final String CONFIRMED = """
            {"id":"11111111-1111-1111-1111-111111111111","type":"BOOKING_CONFIRMED",
             "occurredAt":"2026-11-17T10:31:00Z","bookingId":42,"eventId":1,"seatId":7,"userId":"alice",
             "amount":1500.00,"paymentRef":"mock_abc123","reason":null}
            """;

    private static final String MARKER = """
            {"id":"22222222-2222-2222-2222-222222222222","type":"BOOKING_HELD",
             "occurredAt":"2026-11-17T10:32:00Z","bookingId":43,"eventId":1,"seatId":8,"userId":"bob",
             "amount":1500.00,"paymentRef":null,"reason":null}
            """;

    @Autowired KafkaTemplate<String, String> kafkaTemplate;
    @Autowired NotificationRepository notificationRepository;
    @Value("${seatlock.kafka.topic}") String topic;

    @Test
    void anEventDeliveredTwiceProducesExactlyOneNotification() {
        kafkaTemplate.send(topic, "same-key", CONFIRMED);
        kafkaTemplate.send(topic, "same-key", CONFIRMED);   // the same event again: at-least-once delivery
        kafkaTemplate.send(topic, "same-key", MARKER);      // same key -> same partition -> processed last

        await().atMost(Duration.ofSeconds(60)).untilAsserted(() ->
                assertThat(notificationRepository.findByBookingId(43L)).hasSize(1));

        assertThat(notificationRepository.findByBookingId(42L)).hasSize(1);
        assertThat(notificationRepository.findByBookingId(42L).get(0).getMessage()).contains("mock_abc123");
    }
}