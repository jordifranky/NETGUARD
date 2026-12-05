package com.netguard.exception;

public class InvalidEveLineException extends RuntimeException {

    public InvalidEveLineException(String message) {
        super(message);
    }

    public InvalidEveLineException(String message, Throwable cause) {
        super(message, cause);
    }
}