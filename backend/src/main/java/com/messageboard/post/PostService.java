package com.messageboard.post;

import com.messageboard.auth.AppUserRepository;
import com.messageboard.common.ForbiddenException;
import com.messageboard.common.NotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    static final long ANONYMOUS = -1L;
    static final int MAX_PAGE_SIZE = 50;

    private final PostRepository posts;
    private final PostLikeRepository likes;
    private final AppUserRepository users;

    public PostService(PostRepository posts, PostLikeRepository likes, AppUserRepository users) {
        this.posts = posts;
        this.likes = likes;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Slice<PostView> feed(Long viewerId, int page, int size) {
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        return posts.findFeed(viewerOrAnon(viewerId), PageRequest.of(Math.max(page, 0), safeSize));
    }

    @Transactional
    public PostView create(long userId, String content) {
        Post post = posts.save(new Post(users.getReferenceById(userId), content.strip()));
        return view(post.getId(), userId);
    }

    @Transactional
    public void delete(long userId, long postId) {
        Post post = posts.findById(postId).orElseThrow(() -> notFound(postId));
        if (!post.isOwnedBy(userId)) {
            throw new ForbiddenException("You can only delete your own posts");
        }
        posts.delete(post);
    }

    @Transactional
    public PostView like(long userId, long postId) {
        requireExists(postId);
        if (likes.like(postId, userId) == 1) {
            posts.adjustLikeCount(postId, 1);
        }
        return view(postId, userId);
    }

    @Transactional
    public PostView unlike(long userId, long postId) {
        requireExists(postId);
        if (likes.unlike(postId, userId) == 1) {
            posts.adjustLikeCount(postId, -1);
        }
        return view(postId, userId);
    }

    private PostView view(long postId, long viewerId) {
        return posts.findView(postId, viewerId).orElseThrow(() -> notFound(postId));
    }

    private void requireExists(long postId) {
        if (!posts.existsById(postId)) {
            throw notFound(postId);
        }
    }

    private static long viewerOrAnon(Long viewerId) {
        return viewerId == null ? ANONYMOUS : viewerId;
    }

    private static NotFoundException notFound(long postId) {
        return new NotFoundException("Post " + postId + " not found");
    }
}
