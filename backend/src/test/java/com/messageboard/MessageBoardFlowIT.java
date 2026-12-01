package com.messageboard;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end API behaviour against a real database. */
class MessageBoardFlowIT extends IntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Test
    void fullFlow_registerPostLikeDelete() throws Exception {
        String alice = register(uniqueName("alice"));
        String bob = register(uniqueName("bob"));

        long postId = createPost(alice, "Hello board");

        // Anyone can read
        mvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) postId)));

        // Likes are idempotent per user
        mvc.perform(put("/api/posts/{id}/like", postId).header("Authorization", bearer(bob)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.likedByMe").value(true));
        mvc.perform(put("/api/posts/{id}/like", postId).header("Authorization", bearer(bob)))
                .andExpect(jsonPath("$.likeCount").value(1));
        mvc.perform(delete("/api/posts/{id}/like", postId).header("Authorization", bearer(bob)))
                .andExpect(jsonPath("$.likeCount").value(0))
                .andExpect(jsonPath("$.likedByMe").value(false));

        // Only the author can delete
        mvc.perform(delete("/api/posts/{id}", postId).header("Authorization", bearer(bob)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/posts/{id}", postId).header("Authorization", bearer(alice)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/posts").param("size", "50"))
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) postId))));
    }

    @Test
    void likeCountStaysCorrectAcrossUsersAndRepeats() throws Exception {
        String author = register(uniqueName("fay"));
        String u1 = register(uniqueName("gus"));
        String u2 = register(uniqueName("hal"));
        long postId = createPost(author, "Count me");

        like(u1, postId);
        like(u1, postId); // repeat: no double count
        like(u2, postId);
        mvc.perform(get("/api/posts").param("size", "50"))
                .andExpect(jsonPath("$.content[?(@.id == " + postId + ")].likeCount").value(org.hamcrest.Matchers.contains(2)));

        mvc.perform(delete("/api/posts/{id}/like", postId).header("Authorization", bearer(u1)))
                .andExpect(jsonPath("$.likeCount").value(1));
        mvc.perform(delete("/api/posts/{id}/like", postId).header("Authorization", bearer(u1))) // repeat: no double decrement
                .andExpect(jsonPath("$.likeCount").value(1));
    }

    @Test
    void feedReportsWhetherThereIsANextPage() throws Exception {
        String token = register(uniqueName("ivy"));
        createPost(token, "one");
        createPost(token, "two");

        mvc.perform(get("/api/posts").param("size", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/api/posts").param("size", "50").param("page", "100000"))
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    private void like(String token, long postId) throws Exception {
        mvc.perform(put("/api/posts/{id}/like", postId).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void writesRequireLogin() throws Exception {
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/posts/1/like")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/posts/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithCorrectAndWrongPassword() throws Exception {
        String name = uniqueName("carol");
        register(name);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(name, "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(name));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(name, "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateUsernameIsConflict() throws Exception {
        String name = uniqueName("dave");
        register(name);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(name, "password123")))
                .andExpect(status().isConflict());
    }

    @Test
    void likeMissingPostIsNotFound() throws Exception {
        String token = register(uniqueName("erin"));
        mvc.perform(put("/api/posts/{id}/like", 999_999).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void prometheusMetricsArePublic() throws Exception {
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk());
    }

    // ---- helpers ----

    private String register(String username) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(username, "password123")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private long createPost(String token, String content) throws Exception {
        String body = mvc.perform(post("/api/posts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value(content))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private static String json(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String uniqueName(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }
}
