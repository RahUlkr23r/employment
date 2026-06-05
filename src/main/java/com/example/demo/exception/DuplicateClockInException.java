package com.example.demo.exception;

public class DuplicateClockInException extends RuntimeException {
    public DuplicateClockInException(String message) {
        super(message);
    }
}
