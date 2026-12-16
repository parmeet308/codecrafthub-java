package com.codecrafthub.exception;

/** Thrown when the id in the URL is not a positive whole number. Turned into a 400 response. */
public class InvalidIdException extends RuntimeException {
    public InvalidIdException() {
        super("Course id must be a positive integer");
    }
}
