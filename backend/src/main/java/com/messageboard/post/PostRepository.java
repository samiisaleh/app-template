package com.messageboard.post;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    // likeCount is a column (no counting); likedByMe is a single primary-key lookup per post.
    String VIEW_SELECT = """
            SELECT new com.messageboard.post.PostView(
                p.id, a.username, p.content, p.createdAt, p.likeCount,
                (SELECT COUNT(l) > 0 FROM PostLike l WHERE l.id.postId = p.id AND l.id.userId = :viewerId))
            FROM Post p JOIN p.author a
            """;

    /**
     * Newest first. Returns a Slice: Spring fetches size+1 rows to know if there is a next page,
     * so there is no COUNT over the whole table. Pass viewerId = -1 for anonymous viewers.
     */
    @Query(VIEW_SELECT + " ORDER BY p.createdAt DESC, p.id DESC")
    Slice<PostView> findFeed(@Param("viewerId") long viewerId, Pageable pageable);

    @Query(VIEW_SELECT + " WHERE p.id = :postId")
    Optional<PostView> findView(@Param("postId") long postId, @Param("viewerId") long viewerId);

    /** The only way like_count changes. Call in the same transaction as the like row insert/delete. */
    @Modifying
    @Query(value = "UPDATE post SET like_count = like_count + :delta WHERE id = :postId", nativeQuery = true)
    void adjustLikeCount(@Param("postId") long postId, @Param("delta") int delta);
}
