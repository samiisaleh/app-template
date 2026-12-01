| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 63.8% / 28.7% |
| Memory: Java heap used (peak / limit) | 62.0 MB / 742.4 MB |
| Garbage-collection pauses (total) | 212.0 ms |
| DB connections busy (peak, pool of 10) | 2.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 12.5 ms |
| `DELETE /api/posts/{id}/like` | 10.7 ms |
| `GET /api/posts` | 6.4 ms |
| `POST /api/auth/login` | 146.0 ms |
| `POST /api/auth/register` | 136.5 ms |
| `POST /api/posts` | 13.1 ms |
| `PUT /api/posts/{id}/like` | 13.7 ms |
