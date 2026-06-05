package com.example.demo.exception;

public class WorkerNotClockedInException extends RuntimeException {
    public WorkerNotClockedInException(String message) {
        super(message);
    }
}
