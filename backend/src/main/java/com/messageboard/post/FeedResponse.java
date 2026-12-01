package com.messageboard.post;

import org.springframework.data.domain.Slice;

import java.util.List;

/** One page of the feed. hasNext tells the client whether "Load more" should be shown. */
public record FeedResponse(List<PostView> content, int page, int size, boolean hasNext) {

    static FeedResponse of(Slice<PostView> slice) {
        return new FeedResponse(slice.getContent(), slice.getNumber(), slice.getSize(), slice.hasNext());
    }
}
