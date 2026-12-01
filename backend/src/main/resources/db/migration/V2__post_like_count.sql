-- Denormalized like count: reading it is free; like/unlike keep it in sync in the same transaction.
ALTER TABLE post ADD COLUMN like_count BIGINT NOT NULL DEFAULT 0;

UPDATE post p SET like_count = c.n
FROM (SELECT post_id, count(*) AS n FROM post_like GROUP BY post_id) c
WHERE c.post_id = p.id;
