package com.seatlock.booking.exception;

public class HoldExpiredException extends RuntimeException{
    public HoldExpiredException(Long bookingId){
        super("The hold for booking " + bookingId +
                " has expired, please pick a seat again");
    }
}
