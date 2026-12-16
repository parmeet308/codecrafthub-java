package com.codecrafthub.exception;

import java.util.List;

/** Thrown when the request has missing or invalid fields. Turned into a 400 response. */
public class InvalidCourseException extends RuntimeException {
    private final List<String> details;

    public InvalidCourseException(List<String> details) {
        super("Validation failed");
        this.details = List.copyOf(details);
    }

    /** One message per problem, e.g. "status is required and must be one of: ..." */
    public List<String> getDetails() {
        return details;
    }
}
