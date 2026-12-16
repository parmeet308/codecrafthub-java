package com.codecrafthub.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * One course a developer wants to learn. This is what gets saved in courses.json
 * and returned by the API.
 *
 * Java uses camelCase (targetDate), but the JSON uses snake_case (target_date).
 * The @JsonProperty annotations tell Jackson which JSON name goes with which field.
 */
@JsonPropertyOrder({"id", "name", "description", "target_date", "status", "created_at", "updated_at"})
public class Course {

    private Long id;
    private String name;
    private String description;

    @JsonProperty("target_date")
    private String targetDate;   // always "YYYY-MM-DD"; checked before it is saved

    private String status;       // "Not Started", "In Progress" or "Completed"

    @JsonProperty("created_at")
    private String createdAt;    // set by the server when the course is added

    @JsonProperty("updated_at")
    private String updatedAt;    // set by the server on every update

    // Jackson needs an empty constructor to build objects when reading JSON.
    public Course() {
    }

    // Getters and setters: Jackson uses these to read and write the fields.
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTargetDate() { return targetDate; }
    public void setTargetDate(String targetDate) { this.targetDate = targetDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
