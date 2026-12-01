package com.messageboard.post;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.Instant;

@Entity
@Table(name = "post_like")
public class PostLike {

    @Embeddable
    public record Id(@Column(name = "post_id") Long postId, @Column(name = "user_id") Long userId)
            implements Serializable {
    }

    @EmbeddedId
    private Id id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected PostLike() {
    }

    public PostLike(long postId, long userId) {
        this.id = new Id(postId, userId);
    }

    public Id getId() { return id; }
}
