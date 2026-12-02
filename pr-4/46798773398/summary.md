| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 1.7 ms | 2.9 ms | 4.5 ms | ✅ |
| Writes (post, like, unlike, delete) | 3.3 ms | 5.6 ms | 12.0 ms | ✅ |
| Logins (password hashing, own budget) | 69.5 ms | 73.8 ms | 80.4 ms | ✅ |

**Load:** fixed ~181 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11767 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
