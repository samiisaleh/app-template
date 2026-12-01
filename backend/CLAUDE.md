# Backend

Package-by-feature under `com.messageboard`: `auth/`, `post/`, plus `config/` (security, JWT) and `common/` (exceptions → problem+json in `GlobalExceptionHandler`).

## Conventions
- Controller → Service → Repository. Controllers stay thin; business rules live in services (throw `NotFoundException` / `ForbiddenException` / `ConflictException`).
- DTOs are Java records. Validate request bodies with Jakarta Validation (`@Valid`).
- Current user: `@AuthenticationPrincipal Jwt jwt`, id = `jwt.getClaim("uid")`.
- Read models: JPQL constructor projections (see `PostRepository.VIEW_SELECT`) — one query, no N+1.
- `ddl-auto: validate`: Hibernate never changes the schema; Flyway does.

## Tests
- `*Test.java` → Surefire (`./mvnw test`): plain Mockito unit tests, or `@WebMvcTest` slices with `@Import({SecurityConfig.class, GlobalExceptionHandler.class})` and `jwt()` from spring-security-test.
- `*IT.java` → Failsafe (`./mvnw verify`): extend `IntegrationTestBase` (full app + real Postgres via Testcontainers, container shared across classes).

## Boot 4 gotchas
- Test annotations moved: `org.springframework.boot.webmvc.test.autoconfigure.{WebMvcTest,AutoConfigureMockMvc}`.
- Testcontainers 2: `org.testcontainers.postgresql.PostgreSQLContainer`; artifacts are `testcontainers-postgresql` etc.
- Use `@MockitoBean` (not `@MockBean`).
- Needs JDK 25 (`JAVA_HOME`) — Maven fails with "release 25 not supported" on older JDKs.
