| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 87.4% / 30.2% |
| Memory: Java heap used (peak / limit) | 56.8 MB / 742.4 MB |
| Garbage-collection pauses (total) | 194.5 ms |
| DB connections busy (peak, pool of 10) | 1.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 4.1 ms |
| `DELETE /api/posts/{id}/like` | 5.8 ms |
| `GET /api/posts` | 3.8 ms |
| `POST /api/auth/login` | 88.8 ms |
| `POST /api/auth/register` | 95.1 ms |
| `POST /api/posts` | 6.7 ms |
| `PUT /api/posts/{id}/like` | 6.9 ms |
