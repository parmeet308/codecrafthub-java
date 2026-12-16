package com.codecrafthub;

import com.codecrafthub.service.CourseService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

/**
 * The entry point. Run it with: mvn spring-boot:run
 *
 * @SpringBootApplication tells Spring to scan this package and its sub-packages
 * (controller, service, model, exception), create the objects it finds, wire them
 * together and start the built-in Tomcat web server.
 */
@SpringBootApplication
public class CodeCraftHubApplication {

    private final CourseService courseService;
    private final Environment environment;

    public CodeCraftHubApplication(CourseService courseService, Environment environment) {
        this.courseService = courseService;
        this.environment = environment;
    }

    public static void main(String[] args) {
        System.out.println("CodeCraftHub API is starting...");
        SpringApplication.run(CodeCraftHubApplication.class, args);
    }

    /** Runs once the server is up, so the port printed is the one actually in use. */
    @EventListener(ApplicationReadyEvent.class)
    public void printStartupInfo() {
        String port = environment.getProperty("local.server.port", "8080");
        System.out.println("Data will be stored in: " + courseService.getDataFile());
        System.out.println("API will be available at: http://localhost:" + port);
    }
}
