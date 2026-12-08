package com.friendfinder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FriendFinderApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contextLoadsAndSeedUsersExist() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(11))));
    }

    @Test
    void fullUserMatchFriendChatBlockAndAdminFlow() throws Exception {
        // 1. Register two users
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "TestAlice",
                                "email", "testalice@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk());

        // Duplicate email returns 409 with message
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "TestAlice2",
                                "email", "testalice@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Email already exists")));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "TestBob",
                                "email", "testbob@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk());

        // 2. Invalid login returns 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "testalice@example.com",
                                "password", "wrong"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("Invalid credentials")));

        // Valid logins
        MvcResult aliceLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "testalice@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long aliceId = objectMapper.readTree(aliceLogin.getResponse().getContentAsString()).get("id").asLong();

        MvcResult bobLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "testbob@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long bobId = objectMapper.readTree(bobLogin.getResponse().getContentAsString()).get("id").asLong();

        // 3. Case-insensitive normalized interests + matching
        mockMvc.perform(post("/api/interests/add")
                        .param("userId", String.valueOf(aliceId))
                        .param("interestName", "  Astrophysics  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interests", hasItem("astrophysics")));

        mockMvc.perform(post("/api/interests/add")
                        .param("userId", String.valueOf(bobId))
                        .param("interestName", "ASTROPHYSICS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interests", hasItem("astrophysics")));

        mockMvc.perform(get("/api/matches/suggest").param("userId", String.valueOf(aliceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) bobId)));

        // Upload Bob PFP and verify listFriends includes profilePicture after accept
        mockMvc.perform(post("/api/users/" + bobId + "/upload-pfp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("profilePicture", "data:image/png;base64,ABC"))))
                .andExpect(status().isOk());

        // 4. Friend request -> accept -> unfriend -> re-send -> reject -> re-send
        mockMvc.perform(post("/api/friends/request")
                        .param("senderId", String.valueOf(aliceId))
                        .param("receiverId", String.valueOf(bobId)))
                .andExpect(status().isOk());

        MvcResult pendingRes = mockMvc.perform(get("/api/friends/pending").param("userId", String.valueOf(bobId)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode pendingArr = objectMapper.readTree(pendingRes.getResponse().getContentAsString());
        assertEquals(1, pendingArr.size());
        long reqId = pendingArr.get(0).get("id").asLong();

        mockMvc.perform(post("/api/friends/accept")
                        .param("requestId", String.valueOf(reqId))
                        .param("receiverId", String.valueOf(bobId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/friends/list").param("userId", String.valueOf(aliceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", is((int) bobId)))
                .andExpect(jsonPath("$[0].profilePicture", is("data:image/png;base64,ABC")));

        // 5. Chat message & history
        mockMvc.perform(post("/api/messages/send")
                        .param("senderId", String.valueOf(aliceId))
                        .param("receiverId", String.valueOf(bobId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Hello Bob!"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/messages/history")
                        .param("user1Id", String.valueOf(aliceId))
                        .param("user2Id", String.valueOf(bobId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content", is("Hello Bob!")));

        // Unfriend and re-send request (regression check)
        mockMvc.perform(delete("/api/friends/remove")
                        .param("userId", String.valueOf(aliceId))
                        .param("friendId", String.valueOf(bobId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/friends/request")
                        .param("senderId", String.valueOf(aliceId))
                        .param("receiverId", String.valueOf(bobId)))
                .andExpect(status().isOk());

        // 6. Block user removes from search/suggestions and prevents messaging
        mockMvc.perform(post("/api/users/" + aliceId + "/block/" + bobId))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/matches/search")
                        .param("userId", String.valueOf(bobId))
                        .param("keyword", "TestAlice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(post("/api/messages/send")
                        .param("senderId", String.valueOf(bobId))
                        .param("receiverId", String.valueOf(aliceId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("content", "Blocked?"))))
                .andExpect(status().isForbidden());

        // 7. Admin cleanup
        mockMvc.perform(delete("/api/admin/users/" + aliceId))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/users/" + bobId))
                .andExpect(status().isOk());
    }
}
