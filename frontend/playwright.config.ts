import { defineConfig, devices } from '@playwright/test'

// End-to-end: a real browser against the built frontend + the real backend and database.
// Needs the backend running on :8080 first (docker compose up -d --wait postgres app).
// Or test a deployed app: PLAYWRIGHT_BASE_URL=https://<app>.up.railway.app npm run e2e
const deployed = process.env.PLAYWRIGHT_BASE_URL
export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: deployed || 'http://localhost:4173',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    // Cloud sessions: point at the preinstalled browser if its version differs.
    launchOptions: { executablePath: process.env.CHROMIUM_PATH || undefined },
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'phone', use: { ...devices['Pixel 7'] } },
  ],
  webServer: deployed ? undefined : {
    // `vite preview` serves the production build and proxies /api to :8080 (vite.config.ts).
    command: 'npm run build && npx vite preview --port 4173 --strictPort',
    url: 'http://localhost:4173',
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
  },
})
