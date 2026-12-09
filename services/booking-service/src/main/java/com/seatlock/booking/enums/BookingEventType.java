package com.seatlock.booking.enums;

public enum BookingEventType {
    BOOKING_HELD,
    BOOKING_CONFIRMED,
    BOOKING_FAILED,
    BOOKING_RELEASED;

    public static BookingEventType forStatus(BookingStatus status){
        return switch(status) {
          case PENDING -> BOOKING_HELD;
          case CONFIRMED -> BOOKING_CONFIRMED;
          case FAILED -> BOOKING_FAILED;
          case RELEASED ->  BOOKING_RELEASED;
        };
    }
}
