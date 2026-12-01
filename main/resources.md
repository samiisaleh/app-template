| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 88.2% / 23.1% |
| Memory: Java heap used (peak / limit) | 61.5 MB / 742.4 MB |
| Garbage-collection pauses (total) | 163.0 ms |
| DB connections busy (peak, pool of 10) | 0.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 3.2 ms |
| `DELETE /api/posts/{id}/like` | 4.1 ms |
| `GET /api/posts` | 3.1 ms |
| `POST /api/auth/login` | 88.3 ms |
| `POST /api/posts` | 7.5 ms |
| `PUT /api/posts/{id}/like` | 6.7 ms |
