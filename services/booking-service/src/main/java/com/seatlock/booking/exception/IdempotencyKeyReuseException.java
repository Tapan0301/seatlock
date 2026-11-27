package com.seatlock.booking.exception;

public class IdempotencyKeyReuseException extends RuntimeException{
    public IdempotencyKeyReuseException(String idempotencyKey){
        super("Idempotency-Key " + idempotencyKey +
                " was already used for a different seat");
    }
}
