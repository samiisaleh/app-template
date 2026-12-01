| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 4.4 ms | 8.7 ms | 32.1 ms | ✅ |
| Writes (post, like, unlike, delete) | 8.3 ms | 15.8 ms | 58.5 ms | ✅ |

**Load:** fixed ~180 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11678 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
