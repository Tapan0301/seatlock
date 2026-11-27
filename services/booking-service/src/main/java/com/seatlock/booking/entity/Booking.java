package com.seatlock.booking.entity;

import com.seatlock.booking.enums.BookingStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long eventId;

    @Column(nullable = false, updatable = false)
    private Long seatId;

    @Column(nullable = false, updatable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(nullable = false, updatable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false)
    private String idempotencyKey;

    @Column(nullable = false, updatable = false)
    private String requestHash;

    @Column(nullable = false, updatable = false)
    private Instant holdExpiresAt;

    private String paymentRef;

    private String failureReason;

    @Version
    private long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Booking(){}

    private Booking(Long eventId, Long seatId, String userId, BigDecimal amount,
                    String idempotencyKey, String requestHash, Instant holdExpiresAt) {
        this.eventId = eventId;
        this.seatId = seatId;
        this.userId = userId;
        this.amount = amount;
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.holdExpiresAt = holdExpiresAt;
        this.status = BookingStatus.PENDING;
    }

    public static Booking hold(Long eventId, Long seatId, String userId, BigDecimal amount,
                               String idempotencyKey, String requestHash, Instant holdExpiresAt){
        return new Booking(eventId, seatId, userId, amount, idempotencyKey, requestHash, holdExpiresAt);
    }

    public void confirm(String paymentRef){
        requirePending();
        this.status = BookingStatus.CONFIRMED;
        this.paymentRef = paymentRef;
    }

    public void fail(String reason){
        requirePending();
        this.status = BookingStatus.FAILED;
        this.failureReason = reason;
    }

    public void release(String reason){
        requirePending();
        this.status = BookingStatus.RELEASED;
        this.failureReason = reason;
    }

    public boolean isPending(){
        return status == BookingStatus.PENDING;
    }

    public boolean isExpired(Instant now){
        return holdExpiresAt.isBefore(now);
    }

    public boolean belongsTo(String userId){
        return this.userId.equals(userId);
    }

    public boolean sameRequest(String requestHash){
        return this.requestHash.equals(requestHash);
    }

    private void requirePending(){
        if(status != BookingStatus.PENDING){
            throw new IllegalStateException("Booking " + id + " is " +
                    status + ", expected PENDING");
        }
    }

    @PrePersist
    void onCreate(){
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate(){
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getEventId() {
        return eventId;
    }

    public Long getSeatId() {
        return seatId;
    }

    public String getUserId() {
        return userId;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public Instant getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
