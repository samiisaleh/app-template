# Backend

Package-by-feature under `com.messageboard`: `auth/`, `post/`, plus `config/` (security, JWT) and `common/` (exceptions → problem+json in `GlobalExceptionHandler`).

## Conventions
- Controller → Service → Repository. Controllers stay thin; business rules live in services (throw `NotFoundException` / `ForbiddenException` / `ConflictException`).
- DTOs are Java records. Validate request bodies with Jakarta Validation (`@Valid`).
- Current user: `@AuthenticationPrincipal Jwt jwt`, id = `jwt.getClaim("uid")`.
- Read models: JPQL constructor projections (see `PostRepository.VIEW_SELECT`) — one query, no N+1.
- `ddl-auto: validate`: Hibernate never changes the schema; Flyway does.
- List endpoints return a `Slice` (fetches size+1 to set `hasNext`), never a `Page`: a `Page` runs `COUNT(*)` over the whole table on every request.
- `post.like_count` is denormalized: change it only via `PostRepository.adjustLikeCount`, in the same transaction as the like row, and only when a row was actually inserted/deleted. Seed data must set it too (`loadtest/seed.sql`).

## Security
- `/api/auth/**` is rate limited per client IP (`app.security.auth-requests-per-minute`, default 30; IPv6 grouped by /64; in-memory, so per instance; capped at 10k active clients, after which newcomers are refused until the minute ends). Client IP: `ClientIpResolver` takes the first `X-Forwarded-For` entry only when the connection comes from a trusted proxy range (private, `100.64.0.0/10` = Railway's internal proxies), else the connection address. Safe because Railway's edge overwrites client-sent `X-Forwarded-For` (verified live). Re-verify on any other host. Anything that signs up many users from one IP must raise it: `IntegrationTestBase` and the compose `app` service (load test) do.
- Failed logins take the same time whether or not the username exists (`AuthService` hashes against a dummy). Keep it that way.
- API responses send `Content-Security-Policy: default-src 'none'` (JSON only, never HTML).

## Tests
- `*Test.java` → Surefire (`./mvnw test`): plain Mockito unit tests, or `@WebMvcTest` slices with `@Import({SecurityConfig.class, GlobalExceptionHandler.class})` and `jwt()` from spring-security-test.
- `*IT.java` → Failsafe (`./mvnw verify`): extend `IntegrationTestBase` (full app + real Postgres via Testcontainers, container shared across classes).

## Boot 4 gotchas
- Test annotations moved: `org.springframework.boot.webmvc.test.autoconfigure.{WebMvcTest,AutoConfigureMockMvc}`.
- Testcontainers 2: `org.testcontainers.postgresql.PostgreSQLContainer`; artifacts are `testcontainers-postgresql` etc.
- Use `@MockitoBean` (not `@MockBean`).
- Needs JDK 25 (`JAVA_HOME`) — Maven fails with "release 25 not supported" on older JDKs.
