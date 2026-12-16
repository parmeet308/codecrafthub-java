package com.codecrafthub.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The JSON body a client sends to POST (create) or PUT (update) a course.
 *
 * Why a separate class from Course? It holds only the four fields a client is
 * allowed to set. Fields like "id" or "created_at" in the request are simply
 * ignored, so nobody can overwrite them.
 *
 * For PUT, a field that is left out (null) means "don't change it".
 */
public class CourseRequest {

    private String name;
    private String description;

    @JsonProperty("target_date")
    private String targetDate;

    private String status;

    public CourseRequest() {
    }

    public CourseRequest(String name, String description, String targetDate, String status) {
        this.name = name;
        this.description = description;
        this.targetDate = targetDate;
        this.status = status;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTargetDate() { return targetDate; }
    public void setTargetDate(String targetDate) { this.targetDate = targetDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
