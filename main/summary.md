| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 3.6 ms | 7.5 ms | 18.6 ms | ✅ |
| Writes (post, like, unlike, delete) | 6.9 ms | 14.1 ms | 33.5 ms | ✅ |
| Logins (password hashing, own budget) | 98.3 ms | 145.6 ms | 160.0 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11765 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
