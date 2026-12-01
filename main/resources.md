| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 45.0% / 22.4% |
| Memory: Java heap used (peak / limit) | 61.1 MB / 742.4 MB |
| Garbage-collection pauses (total) | 189.4 ms |
| DB connections busy (peak, pool of 10) | 1.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 5.5 ms |
| `DELETE /api/posts/{id}/like` | 6.9 ms |
| `GET /api/posts` | 4.5 ms |
| `POST /api/auth/login` | 101.8 ms |
| `POST /api/auth/register` | 88.4 ms |
| `POST /api/posts` | 8.8 ms |
| `PUT /api/posts/{id}/like` | 8.3 ms |
