package com.codecrafthub.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

/**
 * Every API response uses this same JSON shape, so clients always know what to expect.
 *
 *   Success: { "success": true,  "message": "Course created", "data": { ... } }
 *   Error:   { "success": false, "error": "Validation failed", "details": [ "..." ] }
 *
 * Fields that are null are left out of the JSON.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"success", "message", "error", "details", "count", "data"})
public record ApiResponse(
        boolean success,
        String message,
        String error,
        List<String> details,
        Integer count,
        Object data) {

    public static ApiResponse ok(Object data) {
        return new ApiResponse(true, null, null, null, null, data);
    }

    public static ApiResponse ok(String message, Object data) {
        return new ApiResponse(true, message, null, null, null, data);
    }

    public static ApiResponse list(List<?> items) {
        return new ApiResponse(true, null, null, null, items.size(), items);
    }

    public static ApiResponse error(String error) {
        return new ApiResponse(false, null, error, null, null, null);
    }

    public static ApiResponse error(String error, List<String> details) {
        return new ApiResponse(false, null, error, details, null, null);
    }
}
