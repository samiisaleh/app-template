package com.messageboard.post;

import com.messageboard.common.GlobalExceptionHandler;
import com.messageboard.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer slice: routing, security rules, validation, JSON shape. Service is mocked. */
@WebMvcTest(PostController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class PostControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PostService postService;

    private final PostView sample = new PostView(1L, "alice", "hi", Instant.parse("2026-01-01T00:00:00Z"), 2, false);

    @Test
    void feedIsPublic() throws Exception {
        when(postService.feed(isNull(), eq(0), eq(20))).thenReturn(new SliceImpl<>(List.of(sample), PageRequest.of(0, 20), true));

        mvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].author").value("alice"))
                .andExpect(jsonPath("$.content[0].likeCount").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void createWithoutTokenIs401() throws Exception {
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"hi\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createWithTokenIs201() throws Exception {
        when(postService.create(7L, "hi")).thenReturn(sample);

        mvc.perform(post("/api/posts").with(jwt().jwt(j -> j.claim("uid", 7L)))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"hi\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void blankContentIs400() throws Exception {
        mvc.perform(post("/api/posts").with(jwt().jwt(j -> j.claim("uid", 7L)))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("content")));
    }

    @Test
    void tooLongContentIs400() throws Exception {
        String body = "{\"content\":\"" + "x".repeat(501) + "\"}";
        mvc.perform(post("/api/posts").with(jwt().jwt(j -> j.claim("uid", 7L)))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }
}
