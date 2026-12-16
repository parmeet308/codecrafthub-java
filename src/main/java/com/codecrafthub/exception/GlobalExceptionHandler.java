package com.codecrafthub.exception;

import com.codecrafthub.model.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * One place that turns every error into a JSON response with the right HTTP status.
 *
 * Without this class Spring would answer errors with its own default format.
 * With it, the controller and service can simply throw an exception, and the
 * client always gets: { "success": false, "error": "...", "details": [...] }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 400: missing or invalid fields
    @ExceptionHandler(InvalidCourseException.class)
    public ResponseEntity<ApiResponse> handleInvalid(InvalidCourseException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage(), ex.getDetails()));
    }

    // 404: no course with that id
    @ExceptionHandler(CourseNotFoundException.class)
    public ResponseEntity<ApiResponse> handleNotFound(CourseNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(ex.getMessage()));
    }

    // 500: courses.json could not be read or saved. The detail goes to the log, not the client.
    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ApiResponse> handleStorage(StorageException ex) {
        log.error("{} Cause: {}", ex.getMessage(), ex.getCause() == null ? "unknown" : ex.getCause().toString());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error(ex.getMessage()));
    }

    // 400: the body is not valid JSON (or is missing)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse> handleBadJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error("Request body must be valid JSON"));
    }

    // 400: the id in the URL is not a number (/api/courses/abc) or is below 1 (/api/courses/0)
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, InvalidIdException.class})
    public ResponseEntity<ApiResponse> handleBadId(Exception ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error("Course id must be a positive integer"));
    }

    // 415: the request didn't say it is sending JSON
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiResponse.error("Send the body as JSON with the header: Content-Type: application/json"));
    }

    // 405: e.g. DELETE /api/courses without an id
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiResponse.error("Method " + ex.getMethod() + " is not allowed on this URL"));
    }

    // 404: a URL that doesn't exist at all
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse> handleNoRoute(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Route " + ex.getHttpMethod() + " /" + ex.getResourcePath() + " not found"));
    }

    // 500: anything unexpected. Log the full error for us; give the client a generic message.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleOther(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error("Internal server error"));
    }
}
