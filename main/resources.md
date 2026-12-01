| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 63.1% / 29.8% |
| Memory: Java heap used (peak / limit) | 61.4 MB / 742.4 MB |
| Garbage-collection pauses (total) | 223.4 ms |
| DB connections busy (peak, pool of 10) | 3.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 7.6 ms |
| `DELETE /api/posts/{id}/like` | 9.4 ms |
| `GET /api/posts` | 6.7 ms |
| `POST /api/auth/login` | 155.9 ms |
| `POST /api/posts` | 13.6 ms |
| `PUT /api/posts/{id}/like` | 11.8 ms |
