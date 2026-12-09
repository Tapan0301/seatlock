package com.seatlock.notification.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String eventUid;

    @Column(nullable = false, updatable = false)
    private String eventType;

    @Column(nullable = false, updatable = false)
    private Long bookingId;

    @Column(nullable = false, updatable = false)
    private String userId;

    @Column(nullable = false, updatable = false, length = 500)
    private String message;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Notification() { } // JPA only

    public Notification(String eventUid, String eventType, Long bookingId, String userId, String message) {
        this.eventUid = eventUid;
        this.eventType = eventType;
        this.bookingId = bookingId;
        this.userId = userId;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getEventUid() { return eventUid; }
    public String getEventType() { return eventType; }
    public Long getBookingId() { return bookingId; }
    public String getUserId() { return userId; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}