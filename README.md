# Message Board

<!-- template-only:start -->
> **App template.** Open a Claude Code session on this repo and say *"new app: <your idea>"*. Claude creates a new repo from this template, renames it, builds the MVP with tests, and opens a PR. The message board below is the reference example.
<!-- template-only:end -->

A public message board: anyone can read, signed-in users can post, like and delete their own posts.

**Stack:** Spring Boot 4.2 · Java 25 · Maven · PostgreSQL 18 · React 19 + TypeScript (Vite) · k6 · Prometheus · Grafana

## Quick start
```bash
cd backend && ./mvnw -q package -DskipTests && cd ..
docker compose up -d --build --wait      # Postgres, API :8080, Prometheus :9090, Grafana :3000
cd frontend && npm install && npm run dev  # UI on http://localhost:5173
```

## Tests
```bash
cd backend && ./mvnw verify     # unit + integration tests (Testcontainers, needs Docker)
cd frontend && npm test
./loadtest/run.sh               # k6 load test + Grafana screenshot in loadtest/results/
```

## What happens on a pull request
1. **CI**: backend and frontend tests, lint, build.
2. **Load test**: k6 runs against the full stack. A comment with p95/p99, throughput, error rate and a Grafana screenshot is posted on the PR. The check fails if the performance budget is missed.
3. **Claude review**: waits for the tests and load test, then reviews the diff *and* both results and posts a short verdict.
4. Comment `@claude <request>` anywhere to have Claude make changes.

See [docs/WORKFLOW.md](docs/WORKFLOW.md) for the phone-first development workflow.
