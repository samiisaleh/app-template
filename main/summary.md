| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 3.1 ms | 5.9 ms | 17.4 ms | ✅ |
| Writes (post, like, unlike, delete) | 8.7 ms | 26.6 ms | 115.7 ms | ✅ |

**Load:** fixed ~180 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11693 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
