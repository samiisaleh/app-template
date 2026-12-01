#!/usr/bin/env bash
# One command: build app, start stack, run k6, screenshot Grafana.
# Output: loadtest/results/{summary.md,summary.json,resources.md,resources.json,dashboard.png}
# Env: DURATION of the steady phase (default 1m; a 20s warm-up comes first)
set -uo pipefail
cd "$(dirname "$0")/.."

(cd backend && ./mvnw -q package -DskipTests) || exit 1
docker compose up -d --build --wait postgres app prometheus grafana || exit 1
mkdir -p loadtest/results

# Same realistic data every run (users, posts, likes): see loadtest/seed.sql
docker compose exec -T postgres psql -q -v ON_ERROR_STOP=1 -U "$(docker compose exec -T postgres printenv POSTGRES_USER)" \
  -d "$(docker compose exec -T postgres printenv POSTGRES_DB)" < loadtest/seed.sql >/dev/null || exit 1

START=$(( $(date +%s) * 1000 - 15000 ))
docker compose run --rm -e DURATION="${DURATION:-1m}" k6 run -o experimental-prometheus-rw load.js
K6_EXIT=$?
sleep 10 # one more scrape so the graphs include the tail of the run
END=$(( $(date +%s) * 1000 ))

python3 loadtest/resources.py "$START" "$END" || echo "WARN: could not read resource metrics"

(cd loadtest && [ -d node_modules ] || npm install --silent) >/dev/null
node loadtest/screenshot.mjs "$START" "$END" loadtest/results/dashboard.png
echo "k6 exit code: $K6_EXIT (0 = all thresholds passed)"
exit $K6_EXIT
