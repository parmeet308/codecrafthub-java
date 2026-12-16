package com.codecrafthub.exception;

/** Thrown when courses.json cannot be read or written. Turned into a 500 response. */
public class StorageException extends RuntimeException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
