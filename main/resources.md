| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 50.8% / 28.2% |
| Memory: Java heap used (peak / limit) | 64.7 MB / 742.4 MB |
| Garbage-collection pauses (total) | 356.5 ms |
| DB connections busy (peak, pool of 10) | 10.0 |
| Requests waiting for a DB connection (peak) | 21.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 38.3 ms |
| `DELETE /api/posts/{id}/like` | 47.2 ms |
| `GET /api/posts` | 94.0 ms |
| `POST /api/posts` | 95.9 ms |
| `PUT /api/posts/{id}/like` | 89.3 ms |
