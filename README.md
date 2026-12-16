# CodeCraftHub (Java + Spring Boot)

CodeCraftHub is a personal learning goal tracker for developers. You keep a list of the courses you want to take, give each one a target date, and move it from **Not Started** to **In Progress** to **Completed**.

This project is the **backend**: a REST API built with Java 17 and Spring Boot 3. It stores everything in a plain JSON text file (`courses.json`), so there is no database to install. A browser dashboard (`dashboard.html`) is included so you can use the API without curl.

## Features

- Add, list, view, update and delete courses (full CRUD)
- Data is saved in `courses.json`, which is created automatically on first run
- Jackson maps Java's camelCase fields (`targetDate`) to snake_case JSON (`target_date`)
- Input checks with clear error messages: required fields, a real `YYYY-MM-DD` date, and an allowed status
- The same JSON response shape every time, with the right HTTP status codes
- Extras: a statistics endpoint (`/api/courses/stats`), search (`?search=`) and a status filter (`?status=`)
- CORS is enabled, so a web page in your browser can call the API
- 30 automated tests (JUnit 5 + MockMvc) and 16 curl test cases

## Installation

You need:

| Software | Version | Check with |
|---|---|---|
| JDK | 17 or later (17 and 21 are long-term-support releases) | `java -version` |
| Apache Maven | 3.6.3 or later | `mvn -v` |
| git, curl | any | `git --version`, `curl --version` |

Then build. This downloads Spring Boot the first time, compiles the code, runs the tests and creates `target/codecrafthub-1.0.0.jar`:

```bash
cd codecrafthub-java
mvn clean install
```

## Running the application

```bash
mvn spring-boot:run
```

You should see, among Spring's own log lines:

```
CodeCraftHub API is starting...
Data will be stored in: /path/to/codecrafthub-java/courses.json
API will be available at: http://localhost:8080
```

Leave this terminal open; press `Ctrl+C` to stop the server. You can also run the built jar directly with `java -jar target/codecrafthub-1.0.0.jar`.

To use a different port, run `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`.

To use the dashboard, open `dashboard.html` in your browser while the server is running.

## API endpoints

Base URL: `http://localhost:8080/api/courses`

| Method | URL                   | What it does                                                    | Success |
|--------|-----------------------|-----------------------------------------------------------------|---------|
| GET    | `/api/courses`        | List all courses. Optional `?search=text` and `?status=In Progress` | 200 |
| GET    | `/api/courses/stats`  | Total number of courses and the count for each status          | 200     |
| GET    | `/api/courses/{id}`   | Get one course                                                  | 200     |
| POST   | `/api/courses`        | Add a course (all 4 fields required)                            | 201     |
| PUT    | `/api/courses/{id}`   | Update a course (send only the fields you want to change)       | 200     |
| DELETE | `/api/courses/{id}`   | Delete a course                                                 | 200     |

### A course

| JSON field    | Java field    | Who sets it | Rules                                        |
|---------------|---------------|-------------|----------------------------------------------|
| `id`          | `id`          | server      | Starts at 1 and goes up by one               |
| `name`        | `name`        | you         | Required, up to 100 characters               |
| `description` | `description` | you         | Required, up to 500 characters               |
| `target_date` | `targetDate`  | you         | Required, a real date in `YYYY-MM-DD` format |
| `status`      | `status`      | you         | `Not Started`, `In Progress` or `Completed`  |
| `created_at`  | `createdAt`   | server      | When the course was added (UTC)              |
| `updated_at`  | `updatedAt`   | server      | When it was last changed (UTC)               |

### Examples

**Add a course**
```bash
curl -X POST http://localhost:8080/api/courses \
  -H "Content-Type: application/json" \
  -d '{"name": "Python Basics", "description": "Learn Python fundamentals", "target_date": "2025-12-31", "status": "Not Started"}'
```
Response (`201 Created`):
```json
{
  "success": true,
  "message": "Course created",
  "data": {
    "id": 1,
    "name": "Python Basics",
    "description": "Learn Python fundamentals",
    "target_date": "2025-12-31",
    "status": "Not Started",
    "created_at": "2026-12-16T12:00:00.000Z"
  }
}
```

**Get all courses**
```bash
curl http://localhost:8080/api/courses
```
```json
{ "success": true, "count": 1, "data": [ { "id": 1, "name": "Python Basics", ... } ] }
```

**Get one course**
```bash
curl http://localhost:8080/api/courses/1
```

**Update a course** (only the status changes; the other fields stay the same)
```bash
curl -X PUT http://localhost:8080/api/courses/1 \
  -H "Content-Type: application/json" \
  -d '{"status": "In Progress"}'
```

**Delete a course**
```bash
curl -X DELETE http://localhost:8080/api/courses/1
```

**Statistics**
```bash
curl http://localhost:8080/api/courses/stats
```
```json
{ "success": true, "data": { "total": 3, "byStatus": { "Not Started": 1, "In Progress": 1, "Completed": 1 } } }
```

### Errors

Every error has the same shape:
```json
{ "success": false, "error": "Validation failed", "details": ["status is required and must be one of: Not Started, In Progress, Completed"] }
```

| Status | When |
|--------|------|
| 400 Bad Request | A required field is missing, the date or status is invalid, the JSON is malformed, or the id is not a positive whole number |
| 404 Not Found | No course has that id, or the URL doesn't exist |
| 405 Method Not Allowed | For example, `DELETE /api/courses` with no id |
| 415 Unsupported Media Type | The request is missing `-H "Content-Type: application/json"` |
| 500 Internal Server Error | `courses.json` can't be read (for example, it contains broken JSON) or can't be saved |

## Testing

**1. Automated tests.** These don't need the server running, and they use their own data file in `target/`, so your real courses are untouched:
```bash
mvn test
```
The 30 tests cover every endpoint, every error case, the snake_case names in the saved file, and CORS.

**2. curl test cases.** These run against the live server. Start `mvn spring-boot:run` first, then in a second terminal:
```bash
bash test_api.sh
```
Each case prints PASS or FAIL against the expected status code: 6 successful operations and 10 error scenarios.

## Project structure

A simple layered design. Each layer has one job, and requests flow from top to bottom:

```
HTTP request
   │
   ▼
CourseController   →  reads the URL and JSON, returns the response       (controller/)
   │
   ▼
CourseService      →  rules: validation, ids, timestamps; reads and writes courses.json   (service/)
   │
   ▼
courses.json       →  the data, stored as JSON by Jackson

GlobalExceptionHandler turns any exception thrown above into a JSON error   (exception/)
```

```
codecrafthub-java/
├── pom.xml                                   Maven build: Spring Boot 3.5, Java 17
├── src/main/java/com/codecrafthub/
│   ├── CodeCraftHubApplication.java          Main class: starts the server, prints startup info
│   ├── controller/CourseController.java      REST endpoints, including /stats
│   ├── service/CourseService.java            Business logic and file storage
│   ├── model/
│   │   ├── Course.java                       A stored course (camelCase in Java, snake_case in JSON)
│   │   ├── CourseRequest.java                What a client may send in POST/PUT
│   │   └── ApiResponse.java                  The shared response shape
│   └── exception/
│       ├── GlobalExceptionHandler.java       Maps exceptions to HTTP status + JSON
│       ├── CourseNotFoundException.java      → 404
│       ├── InvalidCourseException.java       → 400 (with a list of problems)
│       ├── InvalidIdException.java           → 400
│       └── StorageException.java             → 500
├── src/main/resources/application.properties Port (8080) and data file location
├── src/test/java/com/codecrafthub/CourseApiTest.java   Automated tests
├── test_api.sh                               curl test cases
├── dashboard.html                            Browser dashboard for this API
├── BOLT_PROMPT.md                            Prompt for generating the dashboard in Bolt
└── courses.json                              Your data (created automatically)
```

## Troubleshooting

| Problem | Fix |
|---|---|
| `Port 8080 was already in use` | Another program uses 8080. Stop it, or start on another port: `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`, and update `API_BASE_URL` in `dashboard.html`. |
| `release version 17 not supported` / `invalid target release` | Maven is using a JDK older than 17. Check with `mvn -v`, and set `JAVA_HOME` to JDK 17 or later. |
| `mvn: command not found` | Install Maven (`brew install maven` on macOS) and open a new terminal. |
| The first build is slow | Maven is downloading Spring Boot into `~/.m2`. Later builds are fast. |
| `curl: (7) Failed to connect` | The server isn't running. Start it with `mvn spring-boot:run` in another terminal. |
| `415 Unsupported Media Type` | Add `-H "Content-Type: application/json"` to the curl command. |
| `Request body must be valid JSON` | Wrap the JSON in single quotes, use double quotes inside, and check for missing commas or braces. |
| `Could not read course data from courses.json` | The file was edited by hand and is no longer valid JSON. Fix it, or replace its contents with `[]`. |
| `courses.json` appears in an unexpected folder | The path in `application.properties` is relative to the folder you started the app from. Start it from the project folder, or set an absolute path. |
| The dashboard says "Cannot reach the API" | Start the server, and check that `API_BASE_URL` at the top of `dashboard.html` is `http://localhost:8080/api/courses`. |

## Notes on design choices

- **Why a separate `CourseRequest` class?** A client can only set the four editable fields. Sending `"id"` or `"created_at"` in a request has no effect.
- **Why `synchronized` methods in the service?** Spring handles requests on many threads. Without it, two requests saving at the same moment could overwrite each other's changes in the file.
- **Why write to a temporary file first?** If the app stops half-way through a save, the real `courses.json` is left untouched.
- **Why read the file on every request?** The file stays the single source of truth, so a hand edit is picked up at once. For one person's course list this is fast enough; for many users you would move to a database.
- **Why `@CrossOrigin("*")`?** The dashboard runs in the browser from another origin. `*` is fine on your own machine; limit it to your site's address before deploying anywhere shared.
