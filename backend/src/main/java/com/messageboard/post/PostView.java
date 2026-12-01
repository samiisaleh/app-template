package com.messageboard.post;

import java.time.Instant;

/** Read model returned by the API: one post plus its like info for the current viewer. */
public record PostView(
        Long id,
        String author,
        String content,
        Instant createdAt,
        long likeCount,
        boolean likedByMe) {
}
