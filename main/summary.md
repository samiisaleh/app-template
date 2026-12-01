| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 27.1 ms | 120.8 ms | 291.9 ms | ✅ |
| Writes (post, like, unlike, delete) | 23.4 ms | 116.6 ms | 262.2 ms | ✅ |

**Load:** fixed ~180 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11691 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
