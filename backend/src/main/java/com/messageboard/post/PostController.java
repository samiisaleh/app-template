package com.messageboard.post;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    public record CreatePostRequest(@NotBlank @Size(max = 500) String content) {
    }

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    /** Public. If a valid token is sent, likedByMe is filled in. */
    @GetMapping
    public PagedModel<PostView> feed(@AuthenticationPrincipal Jwt jwt,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return new PagedModel<>(postService.feed(userIdOrNull(jwt), page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePostRequest req) {
        return postService.create(userId(jwt), req.content());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        postService.delete(userId(jwt), id);
    }

    @PutMapping("/{id}/like")
    public PostView like(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return postService.like(userId(jwt), id);
    }

    @DeleteMapping("/{id}/like")
    public PostView unlike(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return postService.unlike(userId(jwt), id);
    }

    private static long userId(Jwt jwt) {
        return ((Number) jwt.getClaim("uid")).longValue();
    }

    private static Long userIdOrNull(Jwt jwt) {
        return jwt == null ? null : userId(jwt);
    }
}
