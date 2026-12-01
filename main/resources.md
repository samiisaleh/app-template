| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 46.1% / 25.3% |
| Memory: Java heap used (peak / limit) | 60.9 MB / 742.4 MB |
| Garbage-collection pauses (total) | 267.0 ms |
| DB connections busy (peak, pool of 10) | 2.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 8.1 ms |
| `DELETE /api/posts/{id}/like` | 11.4 ms |
| `GET /api/posts` | 7.5 ms |
| `POST /api/posts` | 14.0 ms |
| `PUT /api/posts/{id}/like` | 14.1 ms |
