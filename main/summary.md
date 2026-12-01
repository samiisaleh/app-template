| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 3.5 ms | 7.2 ms | 19.2 ms | ✅ |
| Writes (post, like, unlike, delete) | 6.3 ms | 13.4 ms | 30.8 ms | ✅ |
| Logins (password hashing, own budget) | 101.4 ms | 145.7 ms | 214.6 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11756 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
