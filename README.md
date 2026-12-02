# Student Management System (Spring Boot REST API)

A RESTful **Student & Course Management System** built with **Java 21**, **Spring Boot 4.1.1**, **Spring Data JPA (Hibernate)**, **Spring Security**, **Jakarta Bean Validation**, and **MySQL**.

This application demonstrates a layered Spring Boot backend where clients can perform CRUD operations on students, enroll students in courses using a bidirectional One-to-Many / Many-to-One relational mapping, search/paginate/sort student records, enforce input validation with centralized error handling, and protect endpoints using HTTP Basic authentication.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Tech Stack](#tech-stack)
3. [Project Structure & What Each File Does](#project-structure--what-each-file-does)
4. [Low-Level Design (LLD) & How Everything Connects](#low-level-design-lld--how-everything-connects)
5. [SQL & Database Schema](#sql--database-schema)
6. [How Everything Works (Request Flow & Key Mechanisms)](#how-everything-works-request-flow--key-mechanisms)
7. [API Endpoints Reference](#api-endpoints-reference)
8. [Implementation Steps](#implementation-steps)
9. [Instructions for Running the Application](#instructions-for-running-the-application)
10. [Key Concepts & Learning Outcomes](#key-concepts--learning-outcomes)

---

## Project Overview

The **Student Management System** exposes HTTP/JSON APIs on port **`8081`** backed by a MySQL database (`studentdb`).

Core capabilities implemented in the codebase:
- **Student CRUD**: Create, read all, read by ID, update, and delete students (`/students`).
- **Course Management & Enrollment**: Retrieve all courses (`/courses`) and assign new courses to an existing student (`/students/{studentId}/courses`).
- **Derived Queries, Sorting & Pagination**: Search students by exact name, partial name (`LIKE`), or email; retrieve sorted or paginated results.
- **Validation & Global Error Handling**: Validates incoming student payloads (`@NotBlank`, `@Email`) and formats field errors into structured `400 Bad Request` JSON responses.
- **API Security**: Secures all endpoints with HTTP Basic Authentication (`admin` / `admin123`), while leaving `GET /hello` publicly accessible as a health/greeting endpoint.

---

## Tech Stack

| Layer / Tool | Technology | Version / Notes |
| :--- | :--- | :--- |
| **Language** | Java | 21 |
| **Framework** | Spring Boot (`spring-boot-starter-parent`) | 4.1.1 |
| **Web / REST** | Spring Web MVC (`spring-boot-starter-webmvc`) | Embedded Tomcat, Jackson JSON |
| **Persistence / ORM** | Spring Data JPA + Hibernate (`spring-boot-starter-data-jpa`, `hibernate-core`) | `ddl-auto=update` |
| **Database** | MySQL (`mysql-connector-j`) | `jdbc:mysql://localhost:3306/studentdb` |
| **Validation** | Jakarta Validation (`spring-boot-starter-validation`) | `@Valid`, `@NotBlank`, `@Email` |
| **Security** | Spring Security (`spring-boot-starter-security`) | HTTP Basic Auth, CSRF disabled |
| **Developer Tools** | `spring-boot-devtools` | Optional runtime hot reload |
| **Testing** | `spring-boot-starter-webmvc-test` | JUnit 5 + `MockMvc` |
| **Build Tool** | Apache Maven / Maven Wrapper | `mvnw` / `mvnw.cmd` |

---

## Project Structure & What Each File Does

```text
student-management/
├── pom.xml
├── mvnw / mvnw.cmd
├── HELP.md
└── src/
    ├── main/
    │   ├── java/com/example/uit067/studentmanagement/
    │   │   ├── StudentManagementApplication.java
    │   │   ├── Student.java
    │   │   ├── Course.java
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java
    │   │   ├── controller/
    │   │   │   └── HelloController.java
    │   │   ├── exception/
    │   │   │   └── GlobalExceptionHandler.java
    │   │   └── repository/
    │   │       ├── StudentRepository.java
    │   │       └── CourseRepository.java
    │   └── resources/
    │       └── application.properties
    └── test/
        └── java/com/example/uit067/studentmanagement/
            └── StudentManagementApplicationTests.java
```

### Detailed File Responsibilities

| File | Package / Location | Responsibility |
| :--- | :--- | :--- |
| [`pom.xml`](pom.xml) | Root | Maven Project Object Model defining Spring Boot `4.1.1` parent, Java `21`, and dependencies (Web MVC, Data JPA, Hibernate, MySQL driver, Validation, Security, DevTools, WebMVC Test). |
| [`application.properties`](src/main/resources/application.properties) | `src/main/resources` | Configures app name (`student-management`), server port (`8081`), MySQL datasource URL/credentials, Hibernate DDL mode (`update`), SQL logging (`show-sql=true`), and Spring Security default user (`admin` / `admin123`). |
| [`StudentManagementApplication.java`](src/main/java/com/example/uit067/studentmanagement/StudentManagementApplication.java) | `com.example.uit067.studentmanagement` | Application entry point annotated with `@SpringBootApplication`; bootstraps Spring's IoC container, auto-configuration, component scanning, and embedded web server. |
| [`Student.java`](src/main/java/com/example/uit067/studentmanagement/Student.java) | `com.example.uit067.studentmanagement` | JPA `@Entity` mapped to table `students`. Defines `id`, validated `name` (`@NotBlank`), validated `email` (`@NotBlank`, `@Email`), and `@OneToMany` list of `Course` entities with `CascadeType.ALL`, `orphanRemoval = true`, and `@JsonManagedReference`. |
| [`Course.java`](src/main/java/com/example/uit067/studentmanagement/Course.java) | `com.example.uit067.studentmanagement` | JPA `@Entity` mapped to table `course`. Defines `id`, `courseName`, `credits`, and `@ManyToOne` reference back to `Student` annotated with `@JsonBackReference` to avoid JSON infinite recursion. |
| [`StudentRepository.java`](src/main/java/com/example/uit067/studentmanagement/repository/StudentRepository.java) | `...repository` | Extends `JpaRepository<Student, Integer>`. Inherits CRUD, `Pageable`, and `Sort` operations and declares derived query methods: `findByName`, `findByNameContaining`, and `findByEmail`. |
| [`CourseRepository.java`](src/main/java/com/example/uit067/studentmanagement/repository/CourseRepository.java) | `...repository` | Extends `JpaRepository<Course, Integer>`. Inherits CRUD and listing methods for `Course` entities. |
| [`HelloController.java`](src/main/java/com/example/uit067/studentmanagement/controller/HelloController.java) | `...controller` | `@RestController` exposing all REST endpoints for `/hello`, `/student`, `/students/**`, and `/courses`. Uses constructor injection for `StudentRepository` and `CourseRepository`. |
| [`SecurityConfig.java`](src/main/java/com/example/uit067/studentmanagement/config/SecurityConfig.java) | `...config` | `@Configuration` defining a `SecurityFilterChain` bean that disables CSRF, allows unauthenticated `GET /hello`, requires authentication on all other requests, and enables HTTP Basic authentication. |
| [`GlobalExceptionHandler.java`](src/main/java/com/example/uit067/studentmanagement/exception/GlobalExceptionHandler.java) | `...exception` | `@RestControllerAdvice` intercepting `MethodArgumentNotValidException` thrown by `@Valid` controller arguments and returning a `400 Bad Request` JSON map of `field -> errorMessage`. |
| [`StudentManagementApplicationTests.java`](src/test/java/com/example/uit067/studentmanagement/StudentManagementApplicationTests.java) | `src/test/java/...` | Spring Boot integration test suite using `@SpringBootTest` and `@AutoConfigureMockMvc` (`contextLoads`, `helloEndpointReturnsMessage`, and `invalidStudentDataReturnsBadRequest`). |

---

## Low-Level Design (LLD) & How Everything Connects

### 1. Component & Layer Architecture

The application follows a clean layered architecture where cross-cutting concerns (Security and Global Exception Handling) wrap the Web/Controller layer before calls reach the Persistence layer.

```mermaid
flowchart TD
    Client["HTTP Client (Postman / curl / Browser)"]
    Security["SecurityConfig (SecurityFilterChain - HTTP Basic + CSRF Disabled)"]
    Controller["HelloController (@RestController)"]
    Validator["Jakarta Bean Validation (@Valid)"]
    ExHandler["GlobalExceptionHandler (@RestControllerAdvice)"]
    StudentRepo["StudentRepository (JpaRepository)"]
    CourseRepo["CourseRepository (JpaRepository)"]
    ORM["Hibernate ORM / EntityManager"]
    DB[("MySQL Database: studentdb")]

    Client -->|"HTTP Request + Basic Auth"| Security
    Security -->|"401 Unauthorized (if invalid/missing auth)"| Client
    Security -->|"Authorized Request"| Controller
    Controller -->|"Validate @RequestBody"| Validator
    Validator -->|"MethodArgumentNotValidException"| ExHandler
    ExHandler -->|"400 Bad Request JSON Errors"| Client
    Controller -->|"Student CRUD / Search / Page / Sort"| StudentRepo
    Controller -->|"Course Fetch / Save"| CourseRepo
    StudentRepo --> ORM
    CourseRepo --> ORM
    ORM -->|"JDBC / SQL"| DB
```

### 2. Class Diagram (Entities, Repositories, Controller, Config, Advice)

```mermaid
classDiagram
    class StudentManagementApplication {
        +main(String[] args) void
    }

    class SecurityConfig {
        +securityFilterChain(HttpSecurity http) SecurityFilterChain
    }

    class GlobalExceptionHandler {
        +handleValidationErrors(MethodArgumentNotValidException ex) ResponseEntity~Map~String, String~~
    }

    class HelloController {
        -StudentRepository studentRepository
        -CourseRepository courseRepository
        +HelloController(StudentRepository, CourseRepository)
        +getCourses() List~Course~
        +addCourseToStudent(int studentId, Course course) ResponseEntity~Course~
        +searchByName(String name) List~Student~
        +searchByNameContaining(String keyword) List~Student~
        +searchByEmail(String email) List~Student~
        +getStudentsPage(Pageable pageable) Page~Student~
        +getStudentsSortedByName() List~Student~
        +hello() String
        +getStudent() Student
        +getStudents() List~Student~
        +addStudent(Student student) Student
        +getStudentById(int id) ResponseEntity~Student~
        +updateStudent(int id, Student updatedStudent) ResponseEntity~Student~
        +deleteStudent(int id) ResponseEntity~String~
    }

    class StudentRepository {
        <<interface>>
        +findByName(String name) List~Student~
        +findByNameContaining(String keyword) List~Student~
        +findByEmail(String email) List~Student~
    }

    class CourseRepository {
        <<interface>>
    }

    class Student {
        -Integer id
        -String name
        -String email
        -List~Course~ courses
        +Student()
        +Student(String name, String email)
        +getters() / setters()
    }

    class Course {
        -int id
        -String courseName
        -int credits
        -Student student
        +Course()
        +Course(String courseName, int credits)
        +getters() / setters()
    }

    HelloController --> StudentRepository : uses
    HelloController --> CourseRepository : uses
    HelloController ..> GlobalExceptionHandler : validation errors handled by
    StudentRepository ..> Student : manages
    CourseRepository ..> Course : manages
    Student "1" *-- "0..*" Course : courses (mappedBy = student)
```

### 3. Runtime Request Sequence (Example: Enrolling a Course & Validation Flow)

```mermaid
sequenceDiagram
    actor Client
    participant Filter as SecurityFilterChain
    participant Ctrl as HelloController
    participant Advice as GlobalExceptionHandler
    participant SRepo as StudentRepository
    participant CRepo as CourseRepository
    participant DB as MySQL (studentdb)

    Note over Client,DB: Flow A: Create Student with Invalid Payload
    Client->>Filter: POST /students (Basic Auth + invalid JSON)
    Filter->>Ctrl: Forward authenticated request
    Ctrl->>Advice: @Valid fails -> throws MethodArgumentNotValidException
    Advice-->>Client: 400 Bad Request {field: message}

    Note over Client,DB: Flow B: Add Course to Existing Student
    Client->>Filter: POST /students/1/courses (Basic Auth + Course JSON)
    Filter->>Ctrl: Forward authenticated request
    Ctrl->>SRepo: findById(1)
    SRepo->>DB: SELECT * FROM students WHERE id = 1
    DB-->>SRepo: Student row
    SRepo-->>Ctrl: Optional.of(student)
    Ctrl->>Ctrl: course.setStudent(student)
    Ctrl->>CRepo: save(course)
    CRepo->>DB: INSERT INTO course (course_name, credits, student_id) VALUES (...)
    DB-->>CRepo: Saved Course with generated id
    CRepo-->>Ctrl: savedCourse
    Ctrl-->>Client: 200 OK (Course JSON)
```

---

## SQL & Database Schema

Because `application.properties` sets `spring.jpa.hibernate.ddl-auto=update`, Hibernate inspects the `@Entity` classes (`Student` and `Course`) at startup and automatically creates or updates the tables inside the MySQL database **`studentdb`**.

### Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    STUDENTS ||--o{ COURSE : "has many (student_id FK)"
    STUDENTS {
        INT id PK "AUTO_INCREMENT"
        VARCHAR name "Not blank (validated)"
        VARCHAR email "Valid email (validated)"
    }
    COURSE {
        INT id PK "AUTO_INCREMENT"
        VARCHAR course_name "Course title"
        INT credits "Credit hours"
        INT student_id FK "References students(id)"
    }
```

### Equivalent MySQL DDL Structure

Hibernate maps `Student` to `students` (via `@Table(name = "students")`) and `Course` to `course` (default class-name mapping, with camelCase `courseName` converted to `course_name` by Hibernate's default physical naming strategy):

```sql
-- 1. Create the database configured in application.properties
CREATE DATABASE IF NOT EXISTS studentdb;
USE studentdb;

-- 2. Students table (mapped by Student.java -> @Table(name = "students"))
CREATE TABLE students (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255),
    email VARCHAR(255),
    PRIMARY KEY (id)
);

-- 3. Course table (mapped by Course.java -> default table name "course")
CREATE TABLE course (
    id INT NOT NULL AUTO_INCREMENT,
    course_name VARCHAR(255),
    credits INT NOT NULL,
    student_id INT,
    PRIMARY KEY (id),
    CONSTRAINT fk_course_student
        FOREIGN KEY (student_id) REFERENCES students (id)
);
```

### Schema & Relationship Behavior Notes
- **Owning Side of Relationship**: `Course.student` (`@ManyToOne`) owns the `student_id` foreign key column in the `course` table. When assigning a course in `HelloController.addCourseToStudent(...)`, `course.setStudent(student)` must be called before `courseRepository.save(course)` so `student_id` is populated.
- **Cascading & Orphan Removal**: `Student.courses` uses `cascade = CascadeType.ALL` and `orphanRemoval = true`. Saving a `Student` with nested courses persists child courses, and deleting a `Student` via `DELETE /students/{id}` automatically deletes all associated `Course` records.
- **Preventing JSON Infinite Recursion**: Because `Student` references `List<Course>` and `Course` references `Student`, serializing either entity directly with Jackson would cause a `StackOverflowError` / infinite loop. `@JsonManagedReference` on `Student.courses` serializes the child list, while `@JsonBackReference` on `Course.student` omits the back-pointer during JSON serialization.

---

## How Everything Works (Request Flow & Key Mechanisms)

1. **Startup & Auto-Configuration**:
   `StudentManagementApplication.main()` boots Spring Boot. Spring reads `application.properties`, opens a HikariCP connection pool to `jdbc:mysql://localhost:3306/studentdb`, lets Hibernate verify/update the `students` and `course` tables, creates proxy implementations for `StudentRepository` and `CourseRepository`, registers `HelloController` and `GlobalExceptionHandler`, and builds the `SecurityFilterChain` on port `8081`.
2. **Authentication Gate (`SecurityConfig`)**:
   Every incoming HTTP request passes through `SecurityFilterChain`.
   - CSRF protection is disabled so stateless REST clients (`curl`, Postman) can issue `POST`, `PUT`, and `DELETE` requests without CSRF tokens.
   - `GET /hello` is permitted without credentials.
   - Every other endpoint requires an `Authorization: Basic ...` header matching `spring.security.user.name` (`admin`) and `spring.security.user.password` (`admin123`).
3. **Request Mapping & Constructor Injection (`HelloController`)**:
   `HelloController` receives `StudentRepository` and `CourseRepository` via constructor injection. Spring MVC deserializes JSON request bodies into `Student` or `Course` objects using Jackson.
4. **Input Validation & Exception Handling (`Student` + `GlobalExceptionHandler`)**:
   - Endpoints `POST /students` and `PUT /students/{id}` mark the parameter with `@Valid`.
   - Hibernate Validator checks `@NotBlank` on `name` and `@NotBlank` + `@Email` on `email`.
   - If validation fails, Spring throws `MethodArgumentNotValidException`. `GlobalExceptionHandler` catches it via `@RestControllerAdvice` + `@ExceptionHandler`, maps each `FieldError` (`field -> defaultMessage`), and returns HTTP `400 Bad Request`.
5. **Derived Queries, Sorting, and Pagination (`StudentRepository`)**:
   Spring Data JPA parses method names in `StudentRepository` into JPQL/SQL queries at startup:
   - `findByName(name)` -> `WHERE name = ?`
   - `findByNameContaining(keyword)` -> `WHERE name LIKE %?%`
   - `findByEmail(email)` -> `WHERE email = ?`
   - `findAll(Pageable)` -> automatically binds `?page=0&size=5&sort=name,asc` query parameters into a `Page<Student>` response containing content, total elements, and total pages.
   - `findAll(Sort.by("name"))` -> appends `ORDER BY name ASC`.

---

## API Endpoints Reference

Base URL: `http://localhost:8081`

| Method | Endpoint | Auth Required | Description |
| :--- | :--- | :---: | :--- |
| `GET` | `/hello` | No | Returns `"Hello, Spring Boot!"` |
| `GET` | `/student` | Yes | Returns a sample hardcoded `Student` (`Rahul`, `rahul@example.com`) |
| `GET` | `/students` | Yes | Lists all students (including their enrolled courses) |
| `POST` | `/students` | Yes | Creates a new student (validated with `@Valid`) |
| `GET` | `/students/{id}` | Yes | Fetches a student by ID (`200 OK` or `404 Not Found`) |
| `PUT` | `/students/{id}` | Yes | Updates a student's `name` and `email` (`200 OK` or `404 Not Found`) |
| `DELETE` | `/students/{id}` | Yes | Deletes a student by ID (`200 OK` message or `404 Not Found`) |
| `GET` | `/students/search/name/{name}` | Yes | Finds students matching an exact `name` |
| `GET` | `/students/search/name/contains/{keyword}` | Yes | Finds students whose `name` contains `keyword` |
| `GET` | `/students/search/email/{email}` | Yes | Finds students matching `email` |
| `GET` | `/students/page?page=0&size=5&sort=name,asc` | Yes | Returns a paginated & optionally sorted `Page<Student>` |
| `GET` | `/students/sort/name` | Yes | Returns all students sorted ascending by `name` |
| `GET` | `/courses` | Yes | Lists all courses |
| `POST` | `/students/{studentId}/courses` | Yes | Enrolls/adds a new `Course` to the student with `studentId` |

---

## Implementation Steps

The project was built incrementally through the following stages:

1. **Project Initialization (`pom.xml`)**: Bootstrapped a Maven project with Spring Boot `4.1.1` and Java `21`, adding Web MVC, Spring Data JPA, Hibernate, MySQL Connector/J, Validation, Security, and DevTools.
2. **Configuration (`application.properties`)**: Configured custom port `8081`, MySQL datasource (`studentdb`), Hibernate `ddl-auto=update` with SQL logging, and HTTP Basic credentials.
3. **Domain Modeling (`Student.java`, `Course.java`)**: Defined JPA entities with auto-increment primary keys, bean validation annotations on `Student`, and a bidirectional `@OneToMany` / `@ManyToOne` association guarded with `@JsonManagedReference` and `@JsonBackReference`.
4. **Repository Layer (`StudentRepository.java`, `CourseRepository.java`)**: Extended `JpaRepository` and added custom derived finder methods (`findByName`, `findByNameContaining`, `findByEmail`).
5. **Controller & Endpoints (`HelloController.java`)**: Implemented REST endpoints for student CRUD, course assignment, derived searches, sorting, and pagination using `ResponseEntity` for proper HTTP status codes (`200`, `404`).
6. **Validation & Error Handling (`GlobalExceptionHandler.java`)**: Added `@RestControllerAdvice` to convert `MethodArgumentNotValidException` into clean field-level `400 Bad Request` JSON payloads.
7. **Security Configuration (`SecurityConfig.java`)**: Configured `SecurityFilterChain` to permit `GET /hello`, enforce authentication on all other routes, disable CSRF for REST API clients, and enable HTTP Basic auth.
8. **Integration Testing (`StudentManagementApplicationTests.java`)**: Added `MockMvc` tests to verify application context loading, public `/hello` endpoint behavior, and validation error handling.

---

## Instructions for Running the Application

### Prerequisites
- **Java Development Kit (JDK) 21** installed and available on `PATH`.
- **MySQL Server** running locally on port `3306`.
- **Maven** (optional — the included `./mvnw` / `mvnw.cmd` wrapper can be used directly).

### 1. Set Up the MySQL Database

Log in to MySQL and create the `studentdb` database:

```sql
CREATE DATABASE IF NOT EXISTS studentdb;
```

Verify that your local MySQL username/password matches [`src/main/resources/application.properties`](src/main/resources/application.properties) (defaults in the project are `root` / `root`), or update these properties to match your local MySQL setup:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/studentdb
spring.datasource.username=root
spring.datasource.password=root
```

### 2. Build and Run the Application

From the project root directory:

**Windows (PowerShell / Command Prompt):**
```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**
```bash
./mvnw spring-boot:run
```

Once started, the server listens on **`http://localhost:8081`**. Hibernate will automatically create/update the `students` and `course` tables in `studentdb`.

### 3. Verify & Test the API

Default credentials configured in `application.properties`:
- **Username**: `admin`
- **Password**: `admin123`

**Test the public endpoint (no auth required):**
```bash
curl http://localhost:8081/hello
```

**Create a student:**
```bash
curl -u admin:admin123 -X POST http://localhost:8081/students \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Alice Johnson\",\"email\":\"alice@example.com\"}"
```

**Add a course to student ID `1`:**
```bash
curl -u admin:admin123 -X POST http://localhost:8081/students/1/courses \
  -H "Content-Type: application/json" \
  -d "{\"courseName\":\"Database Management Systems\",\"credits\":4}"
```

**List all students (with nested courses):**
```bash
curl -u admin:admin123 http://localhost:8081/students
```

**Fetch paginated & sorted students:**
```bash
curl -u admin:admin123 "http://localhost:8081/students/page?page=0&size=5&sort=name,asc"
```

**Test validation error handling (`400 Bad Request`):**
```bash
curl -u admin:admin123 -X POST http://localhost:8081/students \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"\",\"email\":\"not-an-email\"}"
```

### 4. Running Tests

Ensure MySQL is running (since `@SpringBootTest` loads the full application context and datasource), then run:

```powershell
.\mvnw.cmd test
```

> **Note on Existing Test Suite**: In [`StudentManagementApplicationTests.java`](src/test/java/com/example/uit067/studentmanagement/StudentManagementApplicationTests.java), `invalidStudentDataReturnsBadRequest` tests `POST /students` without an HTTP Basic auth header and expects custom error messages (`"Student name is required"` / `"Please provide a valid email address"`), whereas `SecurityConfig` requires authentication for `/students` and `Student.java` uses default `@NotBlank`/`@Email` messages. Keep this in mind if executing the test suite directly.

---

## Key Concepts & Learning Outcomes

Through designing and implementing this project, the following backend engineering concepts and skills were practiced and achieved:

1. **Spring Boot Auto-Configuration & Dependency Injection**:
   - Understanding `@SpringBootApplication`, IoC container lifecycle, `@Bean` registration, and constructor-based dependency injection in `HelloController`.
2. **RESTful Web Service Design with Spring MVC**:
   - Building resource-oriented endpoints using `@RestController`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PathVariable`, `@RequestBody`, and `ResponseEntity` for explicit HTTP status codes (`200 OK`, `400 Bad Request`, `404 Not Found`).
3. **Object-Relational Mapping (ORM) with JPA & Hibernate**:
   - Mapping Java classes to MySQL tables (`@Entity`, `@Table`, `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`).
   - Modeling bidirectional relationships (`@OneToMany` / `@ManyToOne`) with `mappedBy`, `CascadeType.ALL`, and `orphanRemoval = true`.
   - Resolving bidirectional JSON serialization loops using Jackson's `@JsonManagedReference` and `@JsonBackReference`.
4. **Spring Data JPA Repositories, Pagination & Sorting**:
   - Leveraging `JpaRepository` to eliminate boilerplate SQL/DAO code.
   - Writing derived query methods (`findByName`, `findByNameContaining`, `findByEmail`) and implementing scalable data retrieval with `Pageable` (`Page<Student>`) and `Sort`.
5. **Input Validation & Centralized Exception Handling**:
   - Enforcing data integrity at the API boundary with Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Email`).
   - Implementing clean, consistent API error responses across all controllers using `@RestControllerAdvice` and `@ExceptionHandler`.
6. **Spring Security Fundamentals**:
   - Configuring a custom `SecurityFilterChain` to protect REST endpoints with HTTP Basic authentication while selectively permitting public routes (`GET /hello`) and disabling CSRF for stateless API usage.
7. **Database Integration & Testing**:
   - Connecting a Spring Boot service to a relational MySQL database using JDBC properties and Hibernate schema generation (`ddl-auto=update`).
   - Writing automated HTTP-layer integration tests using `@SpringBootTest` and `MockMvc`.
"# Enterprise-Java" 
