| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 66.7% / 23.0% |
| Memory: Java heap used (peak / limit) | 62.4 MB / 742.4 MB |
| Garbage-collection pauses (total) | 199.4 ms |
| DB connections busy (peak, pool of 10) | 1.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 11.9 ms |
| `DELETE /api/posts/{id}/like` | 6.8 ms |
| `GET /api/posts` | 5.5 ms |
| `POST /api/auth/register` | 98.4 ms |
| `POST /api/posts` | 41.5 ms |
| `PUT /api/posts/{id}/like` | 26.7 ms |
