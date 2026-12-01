---
name: new-app
description: Create a brand-new app repo from this template and build its MVP end to end (repo, rename, domain, tests, PR). Use when the user says "new app", "start an app", or describes an app idea while in the app-template repo.
---

# New app from template

The user gives an idea. You deliver a new GitHub repo with a working, tested MVP and an open PR. **Work autonomously.** Ask a question only if the idea is too vague to pick a core domain; otherwise make sensible MVP choices and list them in the PR.

## 1. Name it
Pick `<slug>` (lowercase-dashes, e.g. `recipe-box`) and `<Display Name>`. Use the user's name if they gave one.

## 2. Create the repo (REST only: GraphQL is blocked in cloud sessions)
```bash
OWNER=$(git remote get-url origin | sed -E 's#.*github.com[/:]([^/]+)/.*#\1#')
env -u GH_TOKEN gh api -X POST repos/$OWNER/app-template/generate \
  -f owner=$OWNER -f name=<slug> -F private=true -f description="<one line>"
```
Then call the `add_repo` tool (owner, repo=<slug>, access "push"), clone it to `/home/user/<slug>` as its result says, and call `register_repo_root`. If the clone is empty, wait ~10 s and retry: generation is async.

## 3. Rename (in the new repo)
`scripts/new-app.sh <slug> "<Display Name>"`. Commit it as "Rename template to <Display Name>" and push to `main`. This keeps the feature PR diff clean.

## 4. Build the MVP on a branch `feat/mvp`
Keep: `auth/`, `common/`, `config/`, `IntegrationTestBase`, all infra (compose, observability, workflows, loadtest/run.sh).
Replace the example `post` domain with the app's core domain, following the same patterns (see `backend/CLAUDE.md`):
- **Schema**: rewrite `V1__init.sql` (keep `app_user`). This is allowed only now, before the first release; afterwards migrations are append-only.
- **Backend**: entity, repository (constructor projections, no N+1), service (rules + domain exceptions), controller (records + validation), `SecurityConfig` public routes.
- **Tests**: unit tests per service and controller slice, plus a `<Pascal>FlowIT` covering the main user journey and auth rules.
- **Frontend**: `api.ts` types and functions, components, `App.tsx`, tests in `App.test.tsx`. Keep it simple and mobile-friendly.
- **Load test**: rewrite `loadtest/load.js` scenarios for the new read and write paths. Keep the thresholds and `handleSummary`.
- **Docs**: rewrite the top of `CLAUDE.md` (one-line description + the API section) and `README.md`. Keep the rules.

## 5. Verify, all green before you push
```bash
pgrep dockerd >/dev/null || (sudo dockerd > /tmp/dockerd.log 2>&1 &); sleep 5
cd backend && ./mvnw -q verify && cd ../frontend && npm ci && npm test && npm run lint && npm run build && cd ..
./loadtest/run.sh    # optional locally, since the PR runs it anyway; worth it if the domain has heavy queries
```
If Docker Hub rate-limits (429), skip the local load test: CI runs it.

## 6. Ship
Commit, push `feat/mvp`, and open the PR with `gh api repos/$OWNER/<slug>/pulls -f head=feat/mvp -f base=main ...`. The PR body lists the MVP scope, the choices you made, and any follow-up ideas. Give the user:
- the repo and PR links
- a 3-line summary of what the MVP does
- **only if this is a personal account** (not an org with an org-level secret): a reminder to add the `CLAUDE_CODE_OAUTH_TOKEN` repo secret, or the AI review will fail

The PR pipeline (tests → k6 report with Grafana screenshot → Claude review) runs on its own.
