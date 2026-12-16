package com.codecrafthub.exception;

/** Thrown when no course has the requested id. Turned into a 404 response. */
public class CourseNotFoundException extends RuntimeException {
    public CourseNotFoundException(long id) {
        super("Course with id " + id + " not found");
    }
}
