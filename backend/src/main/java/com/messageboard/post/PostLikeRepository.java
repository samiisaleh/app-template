package com.messageboard.post;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostLikeRepository extends JpaRepository<PostLike, PostLike.Id> {

    /** Idempotent. Returns 1 if a like was added, 0 if it already existed. */
    @Modifying
    @Query(value = "INSERT INTO post_like (post_id, user_id) VALUES (:postId, :userId) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int like(@Param("postId") long postId, @Param("userId") long userId);

    /** Idempotent. Returns 1 if a like was removed, 0 if there was none. */
    @Modifying
    @Query(value = "DELETE FROM post_like WHERE post_id = :postId AND user_id = :userId", nativeQuery = true)
    int unlike(@Param("postId") long postId, @Param("userId") long userId);
}
