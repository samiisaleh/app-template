| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 91.8% / 26.6% |
| Memory: Java heap used (peak / limit) | 60.6 MB / 742.4 MB |
| Garbage-collection pauses (total) | 165.5 ms |
| DB connections busy (peak, pool of 10) | 3.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 3.4 ms |
| `DELETE /api/posts/{id}/like` | 4.9 ms |
| `GET /api/posts` | 3.5 ms |
| `POST /api/auth/login` | 88.4 ms |
| `POST /api/posts` | 6.0 ms |
| `PUT /api/posts/{id}/like` | 6.2 ms |
