package com.messageboard.post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    String VIEW_SELECT = """
            SELECT new com.messageboard.post.PostView(
                p.id, a.username, p.content, p.createdAt,
                (SELECT COUNT(l) FROM PostLike l WHERE l.id.postId = p.id),
                (SELECT COUNT(l2) > 0 FROM PostLike l2 WHERE l2.id.postId = p.id AND l2.id.userId = :viewerId))
            FROM Post p JOIN p.author a
            """;

    /** Newest first. Pass viewerId = -1 for anonymous viewers. */
    @Query(value = VIEW_SELECT + " ORDER BY p.createdAt DESC, p.id DESC",
            countQuery = "SELECT COUNT(p) FROM Post p")
    Page<PostView> findFeed(@Param("viewerId") long viewerId, Pageable pageable);

    @Query(VIEW_SELECT + " WHERE p.id = :postId")
    Optional<PostView> findView(@Param("postId") long postId, @Param("viewerId") long viewerId);
}
