package com.codecrafthub.controller;

import com.codecrafthub.exception.InvalidIdException;
import com.codecrafthub.model.ApiResponse;
import com.codecrafthub.model.Course;
import com.codecrafthub.model.CourseRequest;
import com.codecrafthub.service.CourseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The REST controller: maps each URL + HTTP method to a Java method.
 *
 * It stays thin on purpose. It reads the request, calls CourseService, and wraps
 * the result in an ApiResponse. Errors are thrown as exceptions and turned into
 * JSON by GlobalExceptionHandler.
 *
 * @CrossOrigin lets a web page from another address (such as the dashboard opened
 * from a file) call this API from the browser. "*" is fine for a local learning
 * project; restrict it to your site's address before deploying anywhere shared.
 */
@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "*")
public class CourseController {

    private final CourseService courseService;

    // Spring creates the CourseService and passes it in (dependency injection).
    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /** GET /api/courses - all courses. Optional: ?search=python&status=In Progress */
    @GetMapping
    public ApiResponse getAll(@RequestParam(required = false) String search,
                              @RequestParam(required = false) String status) {
        List<Course> courses = courseService.getAll(search, status);
        return ApiResponse.list(courses);
    }

    /**
     * GET /api/courses/stats - total courses and the count per status.
     * Spring matches this exact path before /{id}, so "stats" is never read as an id.
     */
    @GetMapping("/stats")
    public ApiResponse getStats() {
        return ApiResponse.ok(courseService.getStats());
    }

    /** GET /api/courses/{id} - one course. */
    @GetMapping("/{id}")
    public ApiResponse getById(@PathVariable long id) {
        return ApiResponse.ok(courseService.getById(checkId(id)));
    }

    /** POST /api/courses - add a course. Answers 201 Created. */
    @PostMapping
    public ResponseEntity<ApiResponse> create(@RequestBody CourseRequest request) {
        Course created = courseService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Course created", created));
    }

    /** PUT /api/courses/{id} - update a course. Send only the fields you want to change. */
    @PutMapping("/{id}")
    public ApiResponse update(@PathVariable long id, @RequestBody CourseRequest request) {
        return ApiResponse.ok("Course updated", courseService.update(checkId(id), request));
    }

    /** DELETE /api/courses/{id} - delete a course. */
    @DeleteMapping("/{id}")
    public ApiResponse delete(@PathVariable long id) {
        return ApiResponse.ok("Course deleted", courseService.delete(checkId(id)));
    }

    /** ids start at 1, so 0 or a negative number is a bad request rather than "not found". */
    private static long checkId(long id) {
        if (id < 1) {
            throw new InvalidIdException();
        }
        return id;
    }
}
