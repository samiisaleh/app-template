---
name: new-app
description: Create a brand-new app repo from this template and build its MVP end to end (repo, rename, domain, tests, PR). Use when the user says "new app", "start an app", or describes an app idea while in the app-template repo.
---

# New app from template

The user gives an idea. You deliver a new GitHub repo with a working, tested MVP and an open PR. **Work autonomously.** Ask a question only if the idea is too vague to pick a core domain; otherwise make sensible MVP choices and list them in the PR.

## 1. Name it
Pick `<slug>` (lowercase-dashes, e.g. `recipe-box`) and `<Display Name>`. Use the user's name if they gave one.

## 2. Create the repo and copy the template in (REST only: GraphQL is blocked in cloud sessions)
```bash
OWNER=$(git -C /home/user/app-template remote get-url origin | sed -E 's#.*github.com[/:]([^/]+)/.*#\1#')
env -u GH_TOKEN gh api -X POST user/repos -f name=<slug> -F private=true -f description="<one line>"
# If OWNER is an organization: gh api -X POST orgs/$OWNER/repos ... instead.
```
Call the `add_repo` tool (owner, repo=<slug>, access "push"). The new repo is empty, so do **not** clone. Instead:
```bash
mkdir /home/user/<slug> && git -C /home/user/app-template archive HEAD | tar -x -C /home/user/<slug>
cd /home/user/<slug> && git init -q -b main && git add -A && git commit -qm "Start from app-template"
git remote add origin https://github.com/$OWNER/<slug>
```
Then call `register_repo_root` (directory `/home/user/<slug>`).

## 3. Rename
`scripts/new-app.sh <slug> "<Display Name>"`, commit "Rename template to <Display Name>", and `git push -u origin main`. Both commits go straight to `main`, which keeps the feature PR diff clean.

## 3b. Deploy (Railway)
`python3 scripts/railway_setup.py $OWNER/<slug>`. It creates the Railway project (PR previews on), Postgres and `web` (both sleep when idle), the always-on `front` (website + coffee wake-up screen) with the public URL, and variables, then waits for the first deploy. The renamed template is a working app, so it goes live now, and the MVP PR gets its own preview URL.
- `Repository ... not accessible`: Railway's GitHub app lacks access. Ask the user to allow it (github.com/settings/installations → Railway → All repositories), then re-run.
- Any other API error (e.g. no token in this environment): skip deploying, finish the MVP, and tell the user what's missing.

## 4. Build the MVP on a branch `feat/mvp`
Keep: `auth/`, `common/`, `config/`, `IntegrationTestBase`, all infra (compose, observability, workflows, loadtest/run.sh).
Replace the example `post` domain with the app's core domain, following the same patterns (see `backend/CLAUDE.md`):
- **Schema**: never edit or delete the existing migrations: step 3b already ran them on the production database, so Flyway would refuse to start (checksum mismatch). Add the next one, `V3__<app>.sql`, that drops the example's `post_like` and `post` tables, changes `app_user` if needed, and creates the app's tables.
- **Backend**: entity, repository (constructor projections, no N+1), service (rules + domain exceptions), controller (records + validation), `SecurityConfig` public routes.
- **Tests**: unit tests per service and controller slice, plus a `<Pascal>FlowIT` covering the main user journey and auth rules.
- **Frontend**: `api.ts` types and functions, components, `App.tsx`, tests in `App.test.tsx`. Keep it simple and mobile-friendly.
- **Browser tests**: rewrite `frontend/e2e/board.spec.ts` (rename it to `<app>.spec.ts`) to cover the app's main user journeys end to end, including one that proves another user can't change someone else's data.
- **Load test**: rewrite `loadtest/load.js` scenarios so every endpoint is hit with a realistic mix (keep the fixed-rate executors, thresholds and `handleSummary`), and rewrite `loadtest/seed.sql` to fill the new tables at realistic volume.
- **Docs**: rewrite the top of `CLAUDE.md` (one-line description + the API section) and `README.md`. Keep the rules.

## 5. Verify, all green before you push
```bash
pgrep dockerd >/dev/null || (sudo dockerd > /tmp/dockerd.log 2>&1 &); sleep 5
cd backend && ./mvnw -q verify && cd ../frontend && npm ci && npm test && npm run lint && npm run build && cd ..
(cd backend && ./mvnw -q package -DskipTests) && docker compose up -d --build --wait postgres app && (cd frontend && npm run e2e); docker compose down -v
./loadtest/run.sh    # optional locally, since the PR runs it anyway; worth it if the domain has heavy queries
```
If Docker Hub rate-limits (429), skip the local load test: CI runs it.

## 6. Ship
Commit, push `feat/mvp`, and open the PR with `gh api repos/$OWNER/<slug>/pulls -f head=feat/mvp -f base=main ...`. The PR body lists the MVP scope, the choices you made, and any follow-up ideas. Give the user:
- the repo and PR links, and the live URL (the PR's own preview link appears on the PR from Railway)
- a 3-line summary of what the MVP does
- **only if this is a personal account** (not an org with an org-level secret): a reminder to add the `CLAUDE_CODE_OAUTH_TOKEN` repo secret, or the AI review will fail

The PR pipeline (tests → k6 report with Grafana screenshot → Claude review) runs on its own.
