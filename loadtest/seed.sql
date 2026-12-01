-- Realistic data volume before every load test, so queries run against real-sized tables.
-- Runs after the app has started (Flyway has migrated). Deterministic: same data every run.
-- UPDATE THIS when the domain changes (new tables that real traffic would read).
TRUNCATE post_like, post, app_user RESTART IDENTITY CASCADE;
SELECT setseed(0.42);

INSERT INTO app_user (username, password_hash)
SELECT 'seed_' || g, '{noop}not-used' FROM generate_series(1, 1000) g;

INSERT INTO post (author_id, content, created_at)
SELECT 1 + (g % 1000), 'Seed post ' || g || ': ' || repeat('lorem ipsum dolor ', 1 + g % 8),
       now() - (g || ' minutes')::interval
FROM generate_series(1, 20000) g;

INSERT INTO post_like (post_id, user_id)
SELECT 1 + floor(random() * 20000)::int, 1 + floor(random() * 1000)::int
FROM generate_series(1, 50000)
ON CONFLICT DO NOTHING;

-- like_count is denormalized (V2 migration): keep it consistent with the seeded likes.
UPDATE post p SET like_count = c.n
FROM (SELECT post_id, count(*) AS n FROM post_like GROUP BY post_id) c
WHERE c.post_id = p.id;

ANALYZE;
