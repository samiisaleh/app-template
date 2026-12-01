package com.messageboard.post;

import com.messageboard.auth.AppUser;
import com.messageboard.auth.AppUserRepository;
import com.messageboard.common.ForbiddenException;
import com.messageboard.common.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** Pure unit tests: business rules only, no Spring, no DB. */
class PostServiceTest {

    PostRepository posts = mock(PostRepository.class);
    PostLikeRepository likes = mock(PostLikeRepository.class);
    AppUserRepository users = mock(AppUserRepository.class);
    PostService service;

    @BeforeEach
    void setUp() {
        service = new PostService(posts, likes, users);
    }

    @Test
    void deleteByNonOwnerIsForbidden() {
        when(posts.findById(10L)).thenReturn(Optional.of(postOwnedBy(1L)));

        assertThatThrownBy(() -> service.delete(2L, 10L)).isInstanceOf(ForbiddenException.class);
        verify(posts, never()).delete(any());
    }

    @Test
    void deleteByOwnerDeletes() {
        Post post = postOwnedBy(1L);
        when(posts.findById(10L)).thenReturn(Optional.of(post));

        service.delete(1L, 10L);

        verify(posts).delete(post);
    }

    @Test
    void deleteMissingPostIsNotFound() {
        when(posts.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(1L, 10L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void likeMissingPostIsNotFound() {
        when(posts.existsById(10L)).thenReturn(false);

        assertThatThrownBy(() -> service.like(1L, 10L)).isInstanceOf(NotFoundException.class);
        verify(likes, never()).like(anyLong(), anyLong());
    }

    @Test
    void feedClampsPageSizeAndUsesAnonymousViewer() {
        when(posts.findFeed(anyLong(), any())).thenReturn(Page.empty());

        service.feed(null, -3, 10_000);

        verify(posts).findFeed(PostService.ANONYMOUS, PageRequest.of(0, PostService.MAX_PAGE_SIZE));
    }

    private static Post postOwnedBy(long userId) {
        AppUser author = new AppUser("u" + userId, "hash");
        ReflectionTestUtils.setField(author, "id", userId);
        return new Post(author, "hi");
    }
}
