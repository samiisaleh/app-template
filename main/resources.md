| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 69.2% / 23.0% |
| Memory: Java heap used (peak / limit) | 62.2 MB / 742.4 MB |
| Garbage-collection pauses (total) | 227.3 ms |
| DB connections busy (peak, pool of 10) | 2.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 12.7 ms |
| `DELETE /api/posts/{id}/like` | 7.3 ms |
| `GET /api/posts` | 4.7 ms |
| `POST /api/auth/login` | 117.5 ms |
| `POST /api/posts` | 14.8 ms |
| `PUT /api/posts/{id}/like` | 11.9 ms |
