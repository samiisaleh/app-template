| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 68.4% / 30.1% |
| Memory: Java heap used (peak / limit) | 64.2 MB / 742.4 MB |
| Garbage-collection pauses (total) | 231.8 ms |
| DB connections busy (peak, pool of 10) | 2.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 9.7 ms |
| `DELETE /api/posts/{id}/like` | 11.7 ms |
| `GET /api/posts` | 8.9 ms |
| `POST /api/auth/register` | 106.3 ms |
| `POST /api/posts` | 16.3 ms |
| `PUT /api/posts/{id}/like` | 15.5 ms |
