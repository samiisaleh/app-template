| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 89.0% / 23.5% |
| Memory: Java heap used (peak / limit) | 62.4 MB / 742.4 MB |
| Garbage-collection pauses (total) | 177.6 ms |
| DB connections busy (peak, pool of 10) | 1.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 3.6 ms |
| `DELETE /api/posts/{id}/like` | 4.7 ms |
| `GET /api/posts` | 3.1 ms |
| `POST /api/auth/login` | 88.1 ms |
| `POST /api/posts` | 6.4 ms |
| `PUT /api/posts/{id}/like` | 6.1 ms |
