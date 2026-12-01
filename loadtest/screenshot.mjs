// Screenshots the Grafana "Load test" dashboard for a time window.
// Usage: node screenshot.mjs <fromEpochMs> <toEpochMs> <out.png>
import { chromium } from 'playwright'

const [from, to, out = 'results/dashboard.png'] = process.argv.slice(2)
const GRAFANA = process.env.GRAFANA_URL || 'http://localhost:3000'
const url = `${GRAFANA}/d/load-test/load-test?orgId=1&from=${from}&to=${to}&kiosk&theme=light`

const browser = await chromium.launch({ executablePath: process.env.CHROMIUM_PATH || undefined })
const page = await browser.newPage({ viewport: { width: 1400, height: 1400 }, deviceScaleFactor: 2 })
await page.goto(url, { waitUntil: 'networkidle' })
await page.waitForTimeout(4000) // let panels finish rendering
await page.screenshot({ path: out, fullPage: true })
await browser.close()
console.log(`saved ${out}`)
