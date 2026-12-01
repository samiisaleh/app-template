| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 1.7 ms | 2.9 ms | 4.3 ms | ✅ |
| Writes (post, like, unlike, delete) | 3.6 ms | 5.3 ms | 14.2 ms | ✅ |
| Logins (password hashing, own budget) | 69.9 ms | 73.5 ms | 79.5 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11755 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
