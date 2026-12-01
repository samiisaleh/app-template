// k6 load test: a FIXED request rate with a realistic traffic mix, against seeded data (seed.sql).
// Fixed rate = every run sends the same load, so runs are comparable even if the app gets slower.
// RULE: every API endpoint real users hit must appear in a scenario below, weighted like real traffic.
//
// Mix (steady phase, ~181 req/s):  anonymous browsing 120/s · member browsing 40/s · writes 20/s · logins 1/s
// Run: ./loadtest/run.sh   (DURATION=1m by default)
import http from 'k6/http'
import { check } from 'k6'

const BASE = __ENV.BASE_URL || 'http://localhost:8080'
const DURATION = __ENV.DURATION || '1m'
const WARMUP = '20s' // JIT warm-up; excluded from the budget
const JSON_HEADERS = { 'Content-Type': 'application/json' }

const steady = (rate, exec) => ({
  executor: 'constant-arrival-rate',
  rate, timeUnit: '1s', duration: DURATION, startTime: WARMUP,
  preAllocatedVUs: Math.ceil(rate / 2), maxVUs: rate * 2, exec, tags: { phase: 'steady' },
})

export const options = {
  scenarios: {
    warmup: { executor: 'constant-arrival-rate', rate: 40, timeUnit: '1s', duration: WARMUP,
              preAllocatedVUs: 20, maxVUs: 80, exec: 'warmup', tags: { phase: 'warmup' } },
    browse: steady(120, 'browse'),
    member_browse: steady(40, 'memberBrowse'),
    write: steady(20, 'write'),
    login: steady(1, 'login'), // returning users; password hashing is slow on purpose
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(95)', 'p(99)'],
  // Performance budget (steady phase only). The PR check fails if any is crossed.
  thresholds: {
    'http_req_failed{phase:steady}': ['rate<0.01'],
    'http_req_duration{kind:read,phase:steady}': ['p(95)<300'],
    'http_req_duration{kind:write,phase:steady}': ['p(95)<500'],
    'http_req_duration{kind:auth,phase:steady}': ['p(95)<1000'], // own budget: hashing is deliberately slow
    dropped_iterations: ['count<50'], // the app could not keep up with the fixed rate
  },
}

const tags = (kind, name) => ({ tags: { kind, name } }) // phase (warmup/steady) comes from the scenario

export function setup() {
  const tokens = []
  const usernames = []
  for (let i = 0; i < 20; i++) {
    const username = `load_${Date.now().toString(36)}_${i}`
    const res = http.post(`${BASE}/api/auth/register`, JSON.stringify({ username, password: 'password123' }), {
      headers: JSON_HEADERS, tags: { phase: 'setup' },
    })
    check(res, { registered: (r) => r.status === 201 })
    tokens.push(res.json('token'))
    usernames.push(username)
  }
  return { tokens, usernames }
}

// Warm up every code path (reads AND writes) so JIT warm-up doesn't land in the measured phase.
export function warmup(data) {
  const r = Math.random()
  if (r < 0.6) browse()
  else if (r < 0.8) memberBrowse(data)
  else write(data)
}

// Most visitors read the first page; fewer scroll deeper (pages 0-4 of 20,000 posts).
const page = () => [0, 0, 0, 0, 1, 1, 2, 3, 4][Math.floor(Math.random() * 9)]
const auth = (data) => ({ ...JSON_HEADERS, Authorization: `Bearer ${data.tokens[Math.floor(Math.random() * data.tokens.length)]}` })

export function browse() {
  const res = http.get(`${BASE}/api/posts?page=${page()}`, tags('read', 'GET /api/posts'))
  check(res, { 'feed 200': (r) => r.status === 200 })
}

// Logged-in reads take a different query path (likedByMe per post).
export function memberBrowse(data) {
  const res = http.get(`${BASE}/api/posts?page=${page()}`, { headers: auth(data), ...tags('read', 'GET /api/posts (member)') })
  check(res, { 'member feed 200': (r) => r.status === 200 })
}

// One write action per iteration, weighted like real use: likes are common, posting less so, deleting rare.
export function write(data) {
  const headers = auth(data)
  const r = Math.random()
  if (r < 0.5) {
    const id = 1 + Math.floor(Math.random() * 20000) // a seeded post
    const res = http.put(`${BASE}/api/posts/${id}/like`, null, { headers, ...tags('write', 'PUT /api/posts/:id/like') })
    check(res, { 'like 200': (x) => x.status === 200 })
  } else if (r < 0.7) {
    const id = 1 + Math.floor(Math.random() * 20000)
    const res = http.del(`${BASE}/api/posts/${id}/like`, null, { headers, ...tags('write', 'DELETE /api/posts/:id/like') })
    check(res, { 'unlike 200': (x) => x.status === 200 })
  } else {
    const created = http.post(`${BASE}/api/posts`, JSON.stringify({ content: `k6 post ${Date.now()}` }), {
      headers, ...tags('write', 'POST /api/posts'),
    })
    check(created, { 'post 201': (x) => x.status === 201 })
    if (r > 0.95 && created.status === 201) {
      const res = http.del(`${BASE}/api/posts/${created.json('id')}`, null, { headers, ...tags('write', 'DELETE /api/posts/:id') })
      check(res, { 'delete 204': (x) => x.status === 204 })
    }
  }
}

// A returning user logs in (exercises the auth rate limiter and password hashing under load).
export function login(data) {
  const username = data.usernames[Math.floor(Math.random() * data.usernames.length)]
  const res = http.post(`${BASE}/api/auth/login`, JSON.stringify({ username, password: 'password123' }), {
    headers: JSON_HEADERS, ...tags('auth', 'POST /api/auth/login'),
  })
  check(res, { 'login 200': (r) => r.status === 200 })
}

// Writes results/summary.md (the PR comment body) and results/summary.json.
export function handleSummary(data) {
  const m = data.metrics
  const ms = (v) => (v === undefined ? 'n/a' : `${v.toFixed(1)} ms`)
  const pass = (name) => {
    const t = m[name]?.thresholds
    return t ? (Object.values(t).every((x) => x.ok) ? '✅' : '❌') : ''
  }
  const row = (label, metric) =>
    `| ${label} | ${ms(m[metric]?.values['avg'])} | ${ms(m[metric]?.values['p(95)'])} | ${ms(m[metric]?.values['p(99)'])} | ${pass(metric)} |`
  const failed = m['http_req_failed{phase:steady}']?.values.rate ?? m.http_req_failed.values.rate
  const dropped = m.dropped_iterations?.values.count ?? 0

  const md = [
    `| | avg | p95 | p99 | budget |`,
    `|---|---|---|---|---|`,
    row('Reads (anonymous + members)', 'http_req_duration{kind:read,phase:steady}'),
    row('Writes (post, like, unlike, delete)', 'http_req_duration{kind:write,phase:steady}'),
    row('Logins (password hashing, own budget)', 'http_req_duration{kind:auth,phase:steady}'),
    '',
    `**Load:** fixed ~181 req/s after ${WARMUP} warm-up, on 20k seeded posts · **Requests:** ${m.http_reqs.values.count} · ` +
      `**Failed:** ${(failed * 100).toFixed(2)}% ${pass('http_req_failed{phase:steady}')} · ` +
      `**Couldn't keep up (dropped):** ${dropped} ${pass('dropped_iterations')}`,
  ].join('\n')

  return {
    'results/summary.json': JSON.stringify(data, null, 2),
    'results/summary.md': md + '\n',
    stdout: md + '\n',
  }
}
