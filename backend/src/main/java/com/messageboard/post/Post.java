package com.messageboard.post;

import com.messageboard.auth.AppUser;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "post")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private AppUser author;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    /** Maintained by SQL (PostRepository.adjustLikeCount), never written through JPA. */
    @Column(name = "like_count", insertable = false, updatable = false)
    private long likeCount;

    protected Post() {
    }

    public Post(AppUser author, String content) {
        this.author = author;
        this.content = content;
    }

    public Long getId() { return id; }
    public AppUser getAuthor() { return author; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public long getLikeCount() { return likeCount; }

    public boolean isOwnedBy(long userId) {
        return author.getId() == userId;
    }
}
