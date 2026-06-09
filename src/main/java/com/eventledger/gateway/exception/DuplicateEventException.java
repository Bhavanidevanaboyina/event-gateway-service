package com.eventledger.gateway.exception;

public class DuplicateEventException
        extends RuntimeException {

    public DuplicateEventException(
            String message
    ) {
        super(message);
    }
}