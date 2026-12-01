| Resource (peak during test) | Value |
|---|---|
| CPU (peak / average) | 49.8% / 28.5% |
| Memory: Java heap used (peak / limit) | 60.8 MB / 742.4 MB |
| Garbage-collection pauses (total) | 273.4 ms |
| DB connections busy (peak, pool of 10) | 3.0 |
| Requests waiting for a DB connection (peak) | 0.0 |
| Threads (peak) | 20.0 |

| Endpoint (server side) | p95 |
|---|---|
| `DELETE /api/posts/{id}` | 10.3 ms |
| `DELETE /api/posts/{id}/like` | 11.9 ms |
| `GET /api/posts` | 7.0 ms |
| `POST /api/auth/login` | 173.2 ms |
| `POST /api/auth/register` | 96.2 ms |
| `POST /api/posts` | 14.9 ms |
| `PUT /api/posts/{id}/like` | 16.0 ms |
