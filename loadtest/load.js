// k6 load test: mostly readers, some writers who post and like.
// Run: ./loadtest/run.sh  (or: docker compose run --rm k6 run -o experimental-prometheus-rw load.js)
import http from 'k6/http'
import { check, sleep } from 'k6'

const BASE = __ENV.BASE_URL || 'http://localhost:8080'
const DURATION = __ENV.DURATION || '1m'
const JSON_HEADERS = { 'Content-Type': 'application/json' }

export const options = {
  scenarios: {
    readers: { executor: 'constant-vus', vus: 40, duration: DURATION, exec: 'read' },
    writers: { executor: 'constant-vus', vus: 10, duration: DURATION, exec: 'write' },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(95)', 'p(99)'],
  // Performance budget: the PR check fails if these are crossed.
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{scenario:readers}': ['p(95)<300'],
    'http_req_duration{scenario:writers}': ['p(95)<500'],
  },
}

export function setup() {
  const tokens = []
  for (let i = 0; i < 10; i++) {
    const username = `load_${Date.now().toString(36)}_${i}`
    const res = http.post(`${BASE}/api/auth/register`, JSON.stringify({ username, password: 'password123' }), {
      headers: JSON_HEADERS,
    })
    check(res, { 'registered': (r) => r.status === 201 })
    tokens.push(res.json('token'))
  }
  return { tokens }
}

export function read() {
  const res = http.get(`${BASE}/api/posts?page=${Math.floor(Math.random() * 3)}`, { tags: { name: 'GET /api/posts' } })
  check(res, { 'feed 200': (r) => r.status === 200 })
  sleep(0.5)
}

export function write(data) {
  const token = data.tokens[__VU % data.tokens.length]
  const auth = { headers: { ...JSON_HEADERS, Authorization: `Bearer ${token}` } }

  const created = http.post(`${BASE}/api/posts`, JSON.stringify({ content: `k6 post ${Date.now()}` }), {
    ...auth, tags: { name: 'POST /api/posts' },
  })
  check(created, { 'post 201': (r) => r.status === 201 })

  if (created.status === 201) {
    const id = created.json('id')
    const liked = http.put(`${BASE}/api/posts/${id}/like`, null, { ...auth, tags: { name: 'PUT /api/posts/:id/like' } })
    check(liked, { 'like 200': (r) => r.status === 200 })
  }
  sleep(1)
}

// Writes summary.json + summary.md (the PR comment body) next to the script.
export function handleSummary(data) {
  const m = data.metrics
  const ms = (v) => (v === undefined ? 'n/a' : `${v.toFixed(1)} ms`)
  const pass = (name) => {
    const t = m[name]?.thresholds
    return t ? (Object.values(t).every((x) => x.ok) ? '✅' : '❌') : ''
  }
  const row = (label, metric) =>
    `| ${label} | ${ms(m[metric]?.values['avg'])} | ${ms(m[metric]?.values['p(95)'])} | ${ms(m[metric]?.values['p(99)'])} | ${pass(metric)} |`

  const md = [
    `| | avg | p95 | p99 | budget |`,
    `|---|---|---|---|---|`,
    row('All requests', 'http_req_duration'),
    row('Readers (GET feed)', 'http_req_duration{scenario:readers}'),
    row('Writers (post + like)', 'http_req_duration{scenario:writers}'),
    '',
    `**Throughput:** ${m.http_reqs.values.rate.toFixed(1)} req/s · **Requests:** ${m.http_reqs.values.count} · ` +
      `**Failed:** ${(m.http_req_failed.values.rate * 100).toFixed(2)}% ${pass('http_req_failed')}`,
  ].join('\n')

  return {
    'results/summary.json': JSON.stringify(data, null, 2),
    'results/summary.md': md + '\n',
    stdout: md + '\n',
  }
}
