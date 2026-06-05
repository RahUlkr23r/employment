package com.example.demo.exception;

public class CannotSettleCurrentMonthException extends RuntimeException {
    public CannotSettleCurrentMonthException(String message) {
        super(message);
    }
}
