# Project Knowledge Hub — Progress Report

**Status:** Phase 1 (Spring Boot 3 REST API + Console HTTP Client + MySQL 8) — **Complete**

## Completed Components

1. **Infrastructure & Config:** `pom.xml` (Spring Boot 3.3.5, Spring Security, JJWT, springdoc-openapi, MySQL, HikariCP, Flyway, jBCrypt, Checkstyle, SpotBugs), Maven Wrapper (`mvnw.cmd`), `docker-compose.yml`, `application.properties`, `logback.xml`, `checkstyle.xml`, `.github/workflows/ci.yml`, `AppConfig`, `BackendConfig`, `OpenApiConfig`.
2. **Database & Bootstrap:** `V1__init_schema.sql` (8 InnoDB tables with UUID PKs, FKs, `CHECK` constraints, `FULLTEXT` search index), `DataSourceFactory`, `AdminBootstrap`.
3. **Domain & Exceptions:** `Role`, `ResourceType`, `ReportType`, `ReportStatus`, `User`, `Project`, `ProjectMember`, `Category`, `Resource`, `ChecklistItem`, `ChecklistItemStatus`, `UserProgress`, `FeedbackReport`, `PageRequest`, `PageResult`, `UserContext`, and domain exceptions (`AccessDeniedException`, `ValidationException`, `NotFoundException`, `ConflictException`, `PasswordChangeRequiredException`).
4. **Repository Layer (DAL):** `TransactionManager`, `JdbcHelper`, and all 7 repository interfaces + prepared-statement JDBC implementations.
5. **Service Layer:** `PasswordHasher`, `AccessControl`, `AuthService`, `UserService`, `ProjectService`, `CategoryService`, `ResourceService`, `ChecklistService`, `FeedbackService`.
6. **REST API Layer:** `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `GlobalExceptionHandler`, `AuthController`, `UserController`, `ProjectController`, `CategoryController`, `ResourceController`, `ChecklistController`, `FeedbackReportController`.
7. **Console HTTP Client:** `ApiClient`, `ApiClientException`, `ConsoleInput`, `ConsoleActions`, `NewJoinerMenu`, `KnowledgeOwnerMenu`, `AdminMenu`, `ConsoleApp`, and `App` (`--console` flag support).

## Next Phase (Phase 2)
- Build the React Web Application consuming the existing `/api/v1` REST API, fronted by Nginx with TLS and Spring Boot Actuator.
