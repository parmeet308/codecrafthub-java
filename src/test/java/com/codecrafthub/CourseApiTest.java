package com.codecrafthub;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Automated tests for every endpoint and every error case.
 *
 * Run with: mvn test
 *
 * @SpringBootTest starts the whole application; MockMvc sends fake HTTP requests
 * to it without opening a real network port. The tests use their own data file
 * in target/, so your real courses.json is never touched.
 */
@SpringBootTest(properties = "codecrafthub.data-file=target/test-courses.json")
@AutoConfigureMockMvc
class CourseApiTest {

    private static final Path TEST_FILE = Path.of("target/test-courses.json");

    private static final String VALID = """
            {"name": "Python Basics", "description": "Learn Python fundamentals",
             "target_date": "2027-12-31", "status": "Not Started"}""";

    @Autowired
    private MockMvc mvc;

    /** Start every test with an empty course list. */
    @BeforeEach
    void resetData() throws Exception {
        Files.writeString(TEST_FILE, "[]");
    }

    // ---------- helpers ----------

    private ResultActions postJson(String body) throws Exception {
        return mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String url, String body) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String course(String name, String status) {
        return """
                {"name": "%s", "description": "About %s", "target_date": "2027-06-01", "status": "%s"}"""
                .formatted(name, name, status);
    }

    // ---------- successful operations ----------

    @Test
    void createCourseReturns201WithGeneratedFields() throws Exception {
        postJson(VALID)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Course created"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.name").value("Python Basics"))
                .andExpect(jsonPath("$.data.target_date").value("2027-12-31"))
                .andExpect(jsonPath("$.data.created_at").exists())
                .andExpect(jsonPath("$.data.updated_at").doesNotExist());
    }

    @Test
    void idsStartAt1AndIncrease() throws Exception {
        postJson(VALID).andExpect(jsonPath("$.data.id").value(1));
        postJson(VALID).andExpect(jsonPath("$.data.id").value(2));
    }

    @Test
    void getAllCourses() throws Exception {
        postJson(VALID);
        postJson(course("Spring Boot", "In Progress"));
        mvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    void getOneCourse() throws Exception {
        postJson(VALID);
        mvc.perform(get("/api/courses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Python Basics"));
    }

    @Test
    void updateChangesOnlyTheFieldsSent() throws Exception {
        postJson(VALID);
        putJson("/api/courses/1", "{\"status\": \"In Progress\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Course updated"))
                .andExpect(jsonPath("$.data.status").value("In Progress"))
                .andExpect(jsonPath("$.data.name").value("Python Basics"))
                .andExpect(jsonPath("$.data.updated_at").exists());
    }

    @Test
    void updateIgnoresIdAndCreatedAtInBody() throws Exception {
        postJson(VALID);
        putJson("/api/courses/1", "{\"id\": 99, \"created_at\": \"hacked\", \"status\": \"Completed\"}")
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.created_at").value(org.hamcrest.Matchers.not("hacked")));
    }

    @Test
    void deleteCourse() throws Exception {
        postJson(VALID);
        mvc.perform(delete("/api/courses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Course deleted"));
        mvc.perform(get("/api/courses/1")).andExpect(status().isNotFound());
    }

    @Test
    void dataIsSavedInTheJsonFileWithSnakeCaseNames() throws Exception {
        postJson(VALID);
        String saved = Files.readString(TEST_FILE);
        assertThat(saved).contains("\"name\" : \"Python Basics\"", "\"target_date\"", "\"created_at\"");
        assertThat(saved).doesNotContain("targetDate", "createdAt");
    }

    @Test
    void statsCountCoursesByStatus() throws Exception {
        postJson(course("A", "Not Started"));
        postJson(course("B", "In Progress"));
        postJson(course("C", "Completed"));
        postJson(course("D", "Completed"));
        mvc.perform(get("/api/courses/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(4))
                .andExpect(jsonPath("$.data.byStatus['Not Started']").value(1))
                .andExpect(jsonPath("$.data.byStatus['In Progress']").value(1))
                .andExpect(jsonPath("$.data.byStatus.Completed").value(2));
    }

    @Test
    void searchAndStatusFilter() throws Exception {
        postJson(VALID);
        postJson(course("Spring Boot", "Completed"));
        mvc.perform(get("/api/courses").param("search", "SPRING")).andExpect(jsonPath("$.count").value(1));
        mvc.perform(get("/api/courses").param("status", "Completed")).andExpect(jsonPath("$.count").value(1));
    }

    // ---------- error cases ----------

    @Test
    void missingRequiredFieldsReturn400WithDetails() throws Exception {
        postJson("{\"name\": \"Only a name\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.details", hasSize(3)));
    }

    @Test
    void invalidStatusReturns400() throws Exception {
        postJson(VALID.replace("Not Started", "Done"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(containsString("status")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2027-02-30", "31-12-2027", "2027-1-5", "tomorrow", ""})
    void invalidDatesReturn400(String badDate) throws Exception {
        postJson(VALID.replace("2027-12-31", badDate)).andExpect(status().isBadRequest());
    }

    @Test
    void blankNameReturns400() throws Exception {
        postJson(VALID.replace("Python Basics", "   ")).andExpect(status().isBadRequest());
    }

    @Test
    void emptyUpdateReturns400() throws Exception {
        postJson(VALID);
        putJson("/api/courses/1", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        postJson("{bad json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Request body must be valid JSON"));
    }

    @Test
    void missingContentTypeReturns415() throws Exception {
        mvc.perform(post("/api/courses").content(VALID)).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void courseNotFoundReturns404() throws Exception {
        mvc.perform(get("/api/courses/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Course with id 999 not found"));
        putJson("/api/courses/999", "{\"status\": \"Completed\"}").andExpect(status().isNotFound());
        mvc.perform(delete("/api/courses/999")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "0", "-1", "1.5"})
    void invalidIdReturns400(String badId) throws Exception {
        mvc.perform(get("/api/courses/" + badId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Course id must be a positive integer"));
    }

    @Test
    void unknownRouteReturnsJson404() throws Exception {
        mvc.perform(get("/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void wrongMethodReturns405() throws Exception {
        mvc.perform(delete("/api/courses")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void corruptedFileReturnsClear500() throws Exception {
        Files.writeString(TEST_FILE, "{ not valid json");
        mvc.perform(get("/api/courses"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value(containsString("Could not read course data")));
    }

    // ---------- CORS ----------

    @Test
    void corsAllowsBrowserCalls() throws Exception {
        // The browser asks first ("preflight") whether it may send a PUT from another origin.
        mvc.perform(options("/api/courses/1")
                        .header("Origin", "http://example.com")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }
}
