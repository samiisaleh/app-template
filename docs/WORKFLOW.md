# Phone-first workflow

You describe features. Claude writes code, tests and PRs. GitHub Actions proves it works and how fast it is. You review and merge from your phone.

## One-time setup (~5 min, all doable on a phone)
1. **Install the Claude GitHub App** on this repo: <https://github.com/apps/claude>. It lets Claude comment on PRs and push fixes.
2. **Add one repo secret** (GitHub → repo → Settings → Secrets and variables → Actions → New secret):
   - `ANTHROPIC_API_KEY` from <https://console.anthropic.com> (billed per use), **or**
   - `CLAUDE_CODE_OAUTH_TOKEN` (uses your Claude subscription; create it with `claude setup-token` on any computer, once).
3. Optional: protect `main` (Settings → Branches) to require the `CI` checks before merging.

## Daily loop
1. Open **Claude app → Code**, pick this repo, and describe the feature:
   > "Add replies to posts. One level deep, newest last. Include tests. Open a PR."
2. Claude works in a cloud sandbox, runs the tests, and opens a PR. You can close the app meanwhile.
3. On the PR (GitHub app), within ~5 min:
   - ✅/❌ CI checks
   - 📈 load-test comment with numbers + Grafana screenshot
   - 🤖 Claude's review
4. Want changes? Comment `@claude make the reply button smaller` on the PR. Done? **Merge.**

## Writing good feature requests
- Say **what** and **why**, plus any constraint ("must stay under 300 ms p95").
- One feature per request: small PRs are reviewed better, by you and by Claude.
- If Claude gets something wrong twice, add the rule to `CLAUDE.md` so it never happens again. That file is the project's memory.

## Scaling to many apps
- Make this repo a **template** (Settings → General → Template repository). Each new app: "Use this template", then ask Claude to replace the message-board domain with the new idea. The tests, CI, load test, review and CLAUDE.md conventions come for free.
- Run **one Claude Code session per app or feature, in parallel**. Each runs in its own cloud sandbox and opens its own PR, so they don't collide.
- Keep each repo's `CLAUDE.md` short and current; it's what lets a fresh agent be productive immediately.
