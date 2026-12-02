| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 2.0 ms | 3.4 ms | 5.1 ms | ✅ |
| Writes (post, like, unlike, delete) | 3.6 ms | 6.0 ms | 7.7 ms | ✅ |
| Logins (password hashing, own budget) | 73.9 ms | 78.2 ms | 91.2 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11756 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
