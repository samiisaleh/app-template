| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 2.4 ms | 5.3 ms | 8.1 ms | ✅ |
| Writes (post, like, unlike, delete) | 6.7 ms | 12.1 ms | 75.1 ms | ✅ |
| Logins (password hashing, own budget) | 79.2 ms | 119.2 ms | 130.4 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11762 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
