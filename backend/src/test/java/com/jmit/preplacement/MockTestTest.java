package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.domain.MockSession;
import com.jmit.preplacement.repository.MockSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Timed mock tests: single use, server-side clock, only the questions that were handed out. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:mock;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MockTestTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MockSessionRepository sessions;

    private JsonNode login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String studentToken() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123").get("token").asText();
        String mEmail = "mock-m-" + UUID.randomUUID() + "@test.local";
        JsonNode m = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mock Mentor\",\"email\":\"" + mEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String mentor = login(mEmail, m.get("temporaryPassword").asText()).get("token").asText();
        String sEmail = "mock-s-" + UUID.randomUUID() + "@test.local";
        JsonNode s = json.readTree(mvc.perform(post("/api/faculty/mentees").header("Authorization", "Bearer " + mentor)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mock Student\",\"email\":\"" + sEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        return login(sEmail, s.get("temporaryPassword").asText()).get("token").asText();
    }

    @Test
    void clockIsKeptByTheServerAndASessionWorksOnce() throws Exception {
        String st = studentToken();
        JsonNode topics = json.readTree(mvc.perform(get("/api/topics").header("Authorization", "Bearer " + st))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long topicId = -1; String level = null;
        for (JsonNode t : topics) {
            JsonNode d = json.readTree(mvc.perform(get("/api/topics/" + t.get("id").asLong()).header("Authorization", "Bearer " + st))
                    .andReturn().getResponse().getContentAsString());
            if (d.get("levels").size() > 0 && d.get("levels").get(0).get("questionCount").asInt() >= 10) {
                topicId = t.get("id").asLong(); level = d.get("levels").get(0).get("level").asText(); break;
            }
        }
        assertThat(topicId).isPositive();

        JsonNode start = json.readTree(mvc.perform(post("/api/mock/start?topicId=" + topicId + "&level=" + level + "&count=10")
                        .header("Authorization", "Bearer " + st)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long id = start.get("sessionId").asLong();
        assertThat(start.get("limitSeconds").asInt()).isEqualTo(10 * 60);
        JsonNode qs = start.get("quiz").get("questions");
        assertThat(qs.size()).isEqualTo(10);

        // a question that was not handed out is refused
        mvc.perform(post("/api/mock/" + id + "/submit").header("Authorization", "Bearer " + st)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"answers\":[{\"questionId\":999999,\"selectedIndex\":0}]}")).andExpect(status().isBadRequest());

        StringBuilder answers = new StringBuilder("{\"answers\":[");
        for (int i = 0; i < qs.size(); i++) {
            answers.append(i > 0 ? "," : "").append("{\"questionId\":").append(qs.get(i).get("id").asLong()).append(",\"selectedIndex\":0}");
        }
        String body = answers.append("]}").toString();
        JsonNode result = json.readTree(mvc.perform(post("/api/mock/" + id + "/submit").header("Authorization", "Bearer " + st)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(result.get("total").asInt()).isEqualTo(10);

        // single use
        mvc.perform(post("/api/mock/" + id + "/submit").header("Authorization", "Bearer " + st)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());

        // too late: pretend the test was started an hour ago
        long id2 = json.readTree(mvc.perform(post("/api/mock/start?topicId=" + topicId + "&level=" + level + "&count=10")
                        .header("Authorization", "Bearer " + st)).andReturn().getResponse().getContentAsString()).get("sessionId").asLong();
        MockSession late = sessions.findById(id2).orElseThrow();
        late.setStartedAt(Instant.now().minusSeconds(3600));
        sessions.save(late);
        mvc.perform(post("/api/mock/" + id2 + "/submit").header("Authorization", "Bearer " + st)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());

        // someone else's session looks like it does not exist
        String other = studentToken();
        mvc.perform(post("/api/mock/" + id2 + "/submit").header("Authorization", "Bearer " + other)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
    }
}
