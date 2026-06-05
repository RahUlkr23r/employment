package com.example.demo.exception;

public class AlreadySettledException extends RuntimeException {
    public AlreadySettledException(String message) {
        super(message);
    }
}
