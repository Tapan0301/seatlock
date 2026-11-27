package com.seatlock.booking.entity;

import com.seatlock.booking.enums.SeatStatus;
import com.seatlock.booking.exception.SeatUnavailableException;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "seat")
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long eventId;

    @Column(nullable = false, updatable = false)
    private String section;

    @Column(nullable = false, updatable = false)
    private String rowLabel;

    @Column(nullable = false, updatable = false)
    private int seatNumber;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private SeatStatus status;

    @Version
    private long version;

    protected Seat() { }

    public Seat(Long eventId, String section, String rowLabel, int seatNumber, BigDecimal price) {
        this.eventId = eventId;
        this.section = section;
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
        this.price = price;
        this.status = SeatStatus.AVAILABLE;
    }

    public void hold(){
        if(status != SeatStatus.AVAILABLE){
            throw new SeatUnavailableException(id);
        }
        status = SeatStatus.HELD;
    }
    public void book(){
        requireHeld();
        status=SeatStatus.BOOKED;
    }
    public void release(){
        requireHeld();
        status=SeatStatus.AVAILABLE;
    }

    private void requireHeld(){
        if(status != SeatStatus.HELD){
            throw new IllegalStateException("Seat " + id + " is " + status + ", expected HELD");
        }
    }

    public Long getId() {
        return id;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getSection() {
        return section;
    }

    public String getRowLabel() {
        return rowLabel;
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }
}
