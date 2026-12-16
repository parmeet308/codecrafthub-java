package com.codecrafthub.service;

import com.codecrafthub.exception.CourseNotFoundException;
import com.codecrafthub.exception.InvalidCourseException;
import com.codecrafthub.exception.StorageException;
import com.codecrafthub.model.Course;
import com.codecrafthub.model.CourseRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The service layer: all the business logic for courses.
 *
 * The controller handles HTTP; this class handles the rules (validation, ids,
 * timestamps) and is the ONLY class that reads or writes courses.json.
 *
 * Why read the file on every request instead of keeping a list in memory?
 * It keeps the file as the single source of truth: if you edit courses.json
 * by hand, the API sees the change at once. For a small personal list this is fast enough.
 */
@Service
public class CourseService {

    /** The only allowed status values, in display order. */
    public static final List<String> VALID_STATUSES = List.of("Not Started", "In Progress", "Completed");

    // "uuuu" + STRICT makes Java reject dates that don't exist, such as 2027-02-30.
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    private final ObjectMapper objectMapper;
    private final Path dataFile;

    // Spring passes in its ObjectMapper (Jackson) and the file path from application.properties.
    public CourseService(ObjectMapper objectMapper,
                         @Value("${codecrafthub.data-file:courses.json}") String dataFile) {
        this.objectMapper = objectMapper;
        this.dataFile = Paths.get(dataFile).toAbsolutePath();
    }

    /** Runs once at startup: create courses.json with an empty list if it doesn't exist yet. */
    @PostConstruct
    public void init() {
        if (!Files.exists(dataFile)) {
            saveCourses(new ArrayList<>());
        }
    }

    public Path getDataFile() {
        return dataFile;
    }

    // -------------------------------------------------------------------------
    // CRUD operations
    //
    // "synchronized" means only one request at a time can run these methods.
    // Spring handles requests on many threads; without it, two requests saving at
    // the same moment could overwrite each other's changes in the file.
    // -------------------------------------------------------------------------

    /** All courses, optionally filtered by a search word and/or a status. */
    public synchronized List<Course> getAll(String search, String status) {
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return loadCourses().stream()
                .filter(c -> query.isEmpty()
                        || c.getName().toLowerCase(Locale.ROOT).contains(query)
                        || c.getDescription().toLowerCase(Locale.ROOT).contains(query))
                .filter(c -> status == null || status.isBlank() || status.equals(c.getStatus()))
                .toList();
    }

    public synchronized Course getById(long id) {
        return findOrThrow(loadCourses(), id);
    }

    public synchronized Course create(CourseRequest request) {
        validate(request, false);
        List<Course> courses = loadCourses();

        Course course = new Course();
        course.setId(nextId(courses));
        applyChanges(course, request);
        course.setCreatedAt(now());

        courses.add(course);
        saveCourses(courses);
        return course;
    }

    /** Update only the fields that were sent; the others keep their old values. */
    public synchronized Course update(long id, CourseRequest request) {
        validate(request, true);
        List<Course> courses = loadCourses();
        Course course = findOrThrow(courses, id);

        applyChanges(course, request);
        course.setUpdatedAt(now());

        saveCourses(courses);
        return course;
    }

    public synchronized Course delete(long id) {
        List<Course> courses = loadCourses();
        Course course = findOrThrow(courses, id);
        courses.remove(course);
        saveCourses(courses);
        return course;
    }

    /** Total number of courses, and how many there are for each status. */
    public synchronized Map<String, Object> getStats() {
        List<Course> courses = loadCourses();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String status : VALID_STATUSES) {
            byStatus.put(status, courses.stream().filter(c -> status.equals(c.getStatus())).count());
        }
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", courses.size());
        stats.put("byStatus", byStatus);
        return stats;
    }

    // -------------------------------------------------------------------------
    // Validation
    // -------------------------------------------------------------------------

    /**
     * Collects every problem with the request, so the client can fix them all at once.
     * partial = false (POST): all four fields are required.
     * partial = true  (PUT):  only the fields that were sent are checked.
     */
    private void validate(CourseRequest r, boolean partial) {
        List<String> errors = new ArrayList<>();
        if (r == null) {
            throw new InvalidCourseException(List.of("Request body must be a JSON object"));
        }

        if (!partial || r.getName() != null) {
            if (isBlank(r.getName())) {
                errors.add("name is required and must be a non-empty string");
            } else if (r.getName().trim().length() > 100) {
                errors.add("name must be at most 100 characters");
            }
        }
        if (!partial || r.getDescription() != null) {
            if (isBlank(r.getDescription())) {
                errors.add("description is required and must be a non-empty string");
            } else if (r.getDescription().trim().length() > 500) {
                errors.add("description must be at most 500 characters");
            }
        }
        if ((!partial || r.getTargetDate() != null) && !isValidDate(r.getTargetDate())) {
            errors.add("target_date is required and must be a valid date in YYYY-MM-DD format");
        }
        // Null check first: List.of(...).contains(null) throws an exception instead of returning false.
        if ((!partial || r.getStatus() != null)
                && (r.getStatus() == null || !VALID_STATUSES.contains(r.getStatus()))) {
            errors.add("status is required and must be one of: " + String.join(", ", VALID_STATUSES));
        }
        if (partial && r.getName() == null && r.getDescription() == null
                && r.getTargetDate() == null && r.getStatus() == null) {
            errors.add("Provide at least one field to update: name, description, target_date, status");
        }

        if (!errors.isEmpty()) {
            throw new InvalidCourseException(errors);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isValidDate(String value) {
        if (value == null || !value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }
        try {
            LocalDate.parse(value, DATE_FORMAT);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Copy the fields that were sent onto the course, trimming extra spaces from text. */
    private static void applyChanges(Course course, CourseRequest r) {
        if (r.getName() != null) course.setName(r.getName().trim());
        if (r.getDescription() != null) course.setDescription(r.getDescription().trim());
        if (r.getTargetDate() != null) course.setTargetDate(r.getTargetDate());
        if (r.getStatus() != null) course.setStatus(r.getStatus());
    }

    private static Course findOrThrow(List<Course> courses, long id) {
        return courses.stream()
                .filter(c -> c.getId() == id)
                .findFirst()
                .orElseThrow(() -> new CourseNotFoundException(id));
    }

    /** ids start at 1: the highest existing id plus one. */
    private static long nextId(List<Course> courses) {
        return courses.stream().mapToLong(Course::getId).max().orElse(0) + 1;
    }

    /** Current time in UTC, e.g. 2026-12-16T12:00:00.123Z */
    private static String now() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS).toString();
    }

    // -------------------------------------------------------------------------
    // File storage (Jackson reads and writes the JSON)
    // -------------------------------------------------------------------------

    private List<Course> loadCourses() {
        try {
            if (!Files.exists(dataFile)) {
                return new ArrayList<>();
            }
            String content = Files.readString(dataFile).trim();
            if (content.isEmpty()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(content, new TypeReference<ArrayList<Course>>() { });
        } catch (IOException e) {
            throw new StorageException(
                    "Could not read course data from courses.json. Check that the file contains valid JSON.", e);
        }
    }

    private void saveCourses(List<Course> courses) {
        try {
            // Write to a temporary file first, then move it over the real one.
            // If the app stops half-way through, courses.json is left untouched.
            Path tmp = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), courses);
            Files.move(tmp, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new StorageException(
                    "Could not save course data to courses.json. Check file permissions and disk space.", e);
        }
    }
}
