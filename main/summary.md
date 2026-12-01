| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 2.4 ms | 5.2 ms | 8.4 ms | ✅ |
| Writes (post, like, unlike, delete) | 4.9 ms | 9.2 ms | 14.9 ms | ✅ |
| Logins (password hashing, own budget) | 78.2 ms | 105.2 ms | 121.3 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11748 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
