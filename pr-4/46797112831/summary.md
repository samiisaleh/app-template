| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 2.2 ms | 3.7 ms | 5.5 ms | ✅ |
| Writes (post, like, unlike, delete) | 3.8 ms | 6.4 ms | 9.6 ms | ✅ |
| Logins (password hashing, own budget) | 81.2 ms | 90.3 ms | 111.4 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11735 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
