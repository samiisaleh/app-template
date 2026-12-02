# Message Board

<!-- template-only:start -->
> **This repo is the app template.** The message board is a working reference example. To start a new app, use the `new-app` skill (`.claude/skills/new-app/SKILL.md`): "new app: <idea>". Improvements that every app should get belong here.
<!-- template-only:end -->

Public message board: anyone reads; logged-in users post, like, and delete their own posts.

## Layout
- `backend/` Spring Boot 4.2, Java 25, Maven, Postgres 18, Flyway, JWT (HS256). See `backend/CLAUDE.md`.
- `frontend/` React 19 + TypeScript + Vite, Vitest. See `frontend/CLAUDE.md`.
- `loadtest/` k6 script + Grafana screenshot. `observability/` Prometheus + Grafana config.
- `.github/workflows/` CI (tests), PR perf test + Claude review, `@claude` mentions.

## Commands
| What | Command |
|---|---|
| Backend unit tests (fast, no Docker) | `cd backend && ./mvnw test` |
| Backend all tests (needs Docker) | `cd backend && ./mvnw verify` |
| Frontend tests / lint / build | `cd frontend && npm test && npm run lint && npm run build` |
| Browser (e2e) tests, desktop + phone | backend up (`docker compose up -d --build --wait postgres app`), then `cd frontend && npm run e2e` |
| Run everything locally | `cd backend && ./mvnw -q package -DskipTests && cd .. && docker compose up -d --build --wait` then `cd frontend && npm run dev` |
| Load test + screenshot | `./loadtest/run.sh` → `loadtest/results/` (summary.md, resources.md, dashboard.png) |
| Cloud session: start Docker first | `pgrep dockerd \|\| (sudo dockerd > /tmp/dockerd.log 2>&1 &)` |

## Deployment (Railway)
- Two Railway services. **`front`** (always on, tiny): Caddy serves the website and proxies `/api/*` to `web` over the private network (`frontend/Dockerfile`, `frontend/Caddyfile`, root dir `frontend/`). **`web`** (sleeps when idle): root `Dockerfile` builds the Spring Boot app (it can also serve the site directly). `backend/Dockerfile` is the fast local/CI variant (prebuilt jar).
- While `web` wakes (~17 s), Caddy keeps retrying the connection (`lb_try_duration`) and the page shows the coffee screen (`CoffeeLoader`, only if loading takes >1 s). Caddy trusts Railway's proxies (`100.64.0.0/10`) so `X-Forwarded-For` still carries the real visitor IP to the rate limiter.
- New app: `python3 scripts/railway_setup.py <owner/repo> [--sleep-front]` creates everything (project with PR previews, Postgres, `web`, `front`, variables, settings, public URL on `front`). `--sleep-front` makes `front` sleep in production too ($0 idle, slower first visit): use it for throwaway/test apps.
- **PR previews cost nothing idle**: they are copied from a never-deployed `pr-base` environment (project `baseEnvironmentId`) where every service, `front` included, sleeps. Change preview settings there, not in production. Service settings go through Railway's API, not files: Railway deprecated `railway.json`. Merge to `main` → production deploys. Every PR gets its own preview environment and URL (own database).
- Service variables: `APP_ENV=prod` (the app refuses to start with the dev `JWT_SECRET`), `JWT_SECRET`, `DB_URL`/`DB_USER`/`DB_PASSWORD` (from the Postgres service), `MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=health`.
- **Sleeps when idle** (Railway Serverless setting on `web` and Postgres): after ~10 min without traffic, it costs nothing; the first visit after takes ~17 s to wake (measured). Sleep settings apply from a service's next deploy. Idle DB connections close after 2 min (`hikari.minimum-idle: 0`) so the app can actually go quiet. Don't add background timers or polling without considering this.
- E2E against a deployed app: `cd frontend && PLAYWRIGHT_BASE_URL=https://<url> npm run e2e`.

## Rules for every change
1. **Tests are required.** New backend behaviour → unit test (`*Test.java`) for logic + integration test (`*IT.java`) for the HTTP flow. New UI behaviour → a test in `*.test.tsx`. New or changed user journey → a Playwright test in `frontend/e2e/`.
2. **Schema changes only via a new Flyway file** `backend/src/main/resources/db/migration/V<next>__<desc>.sql`. Never edit an existing migration.
3. **Every write endpoint requires auth.** Public routes are listed in `SecurityConfig` — keep that list minimal.
4. **Performance budget** (enforced on PRs by k6 at a fixed ~180 req/s on seeded data): p95 < 300 ms reads, < 500 ms writes, < 1% errors, app keeps up with the rate. List endpoints must be paginated. Watch for N+1 queries.
5. Run the relevant tests before committing. Keep PRs small: one feature per PR.
6. Update this file (or the subfolder CLAUDE.md) when you add a command, convention, or gotcha. Keep it short.
7. **Load test follows the API.** New or changed endpoint → add it to `loadtest/load.js` in the scenario real users would hit it from, weighted like real traffic (reads ≫ writes). New tables real users would fill → seed them in `loadtest/seed.sql` at realistic volume. Say what you changed in the PR description.

## API (all under `/api`)
`POST auth/register|login {username,password}` → `{token, username}` ·
`GET posts?page&size` (public) → `{content, page, size, hasNext}` · `POST posts {content}` · `DELETE posts/{id}` (author only) ·
`PUT|DELETE posts/{id}/like` (idempotent). Errors are RFC 9457 problem+json (`detail` field).
