| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 3.8 ms | 8.5 ms | 21.1 ms | ✅ |
| Writes (post, like, unlike, delete) | 6.8 ms | 16.0 ms | 31.4 ms | ✅ |
| Logins (password hashing, own budget) | 108.6 ms | 197.8 ms | 235.9 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11754 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
