package com.messageboard.post;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostLikeRepository extends JpaRepository<PostLike, PostLike.Id> {

    /** Idempotent: liking twice is a no-op. */
    @Modifying
    @Query(value = "INSERT INTO post_like (post_id, user_id) VALUES (:postId, :userId) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    void like(@Param("postId") long postId, @Param("userId") long userId);
}
