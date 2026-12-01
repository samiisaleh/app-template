| | avg | p95 | p99 | budget |
|---|---|---|---|---|
| Reads (anonymous + members) | 6.4 ms | 11.8 ms | 112.6 ms | ✅ |
| Writes (post, like, unlike, delete) | 11.0 ms | 21.2 ms | 124.2 ms | ✅ |

**Load:** fixed ~180 req/s after 20s warm-up, on 20k seeded posts · **Requests:** 11674 · **Failed:** 0.00% ✅ · **Couldn't keep up (dropped):** 0 ✅
