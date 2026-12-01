# Frontend

React 19 + TypeScript + Vite. No router or state library yet: add one only when a feature needs it.

- `src/api.ts`: the only place that calls `fetch`. Add a typed function per endpoint; errors throw `ApiError` with the server's `detail`.
- `src/useSession.ts`: JWT + username in localStorage.
- `src/components/`: small presentational components; `App.tsx` owns state.
- Styling: plain CSS in `src/styles.css` (CSS variables, light/dark via `color-scheme`).
- Dev server proxies `/api` → `localhost:8080` (`vite.config.ts`).

## Tests
Vitest + Testing Library (`npm test`). Stub the network with `mockFetch({ 'METHOD /api/path': () => ({ status, body }) })` from `src/test/fakeApi.ts`; unrouted calls fail the test. Query by role/label/text as a user would, not by class names.

## End-to-end (Playwright)
`e2e/*.spec.ts` drive a real browser (desktop + Pixel 7) against `vite preview` + the real backend on :8080. Cover whole user journeys (sign up → act → see result), not component details. Use unique usernames per test, since the database is shared. In a cloud session, if Playwright's browser version doesn't match, set `CHROMIUM_PATH` to the preinstalled Chromium.

## Waking from sleep
The API sleeps when idle (~17 s to wake). `App.tsx` retries the first feed load on network errors and 502/503/504 for up to 60 s, and shows `CoffeeLoader` only if loading takes >1 s. Real errors (4xx/500) still show immediately. In production the site is served by Caddy (`Caddyfile`), which also waits for the API while it wakes.

