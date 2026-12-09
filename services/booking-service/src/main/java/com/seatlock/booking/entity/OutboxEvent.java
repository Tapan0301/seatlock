package com.seatlock.booking.entity;

import com.seatlock.booking.enums.BookingEventType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "outbox_event")
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String eventUid;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false)
    private BookingEventType eventType;

    @Column(nullable = false, updatable = false)
    private Long bookingId;

    @Column(nullable = false, updatable = false, length = 2000)
    private String payload;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant publishedAt;

    protected OutboxEvent() { } // JPA only

    public OutboxEvent(String eventUid, BookingEventType eventType, Long bookingId, String payload, Instant createdAt) {
        this.eventUid = eventUid;
        this.eventType = eventType;
        this.bookingId = bookingId;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public void markPublished(Instant when) {
        this.publishedAt = when;
    }

    public Long getId() { return id; }
    public String getEventUid() { return eventUid; }
    public BookingEventType getEventType() { return eventType; }
    public Long getBookingId() { return bookingId; }
    public String getPayload() { return payload; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
