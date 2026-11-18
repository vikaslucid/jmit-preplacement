package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.domain.Question;
import com.jmit.preplacement.repository.QuestionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exam-preparation topics (GATE, banking, government exams) are practised like any other topic, but they must not
 * change the placement readiness score or the weakest-topic suggestion.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:examprep;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExamPrepTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired QuestionRepository questions;

    private JsonNode login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String studentToken() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123").get("token").asText();
        String mEmail = "exam-m-" + UUID.randomUUID() + "@test.local";
        JsonNode m = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Exam Mentor\",\"email\":\"" + mEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String mentor = login(mEmail, m.get("temporaryPassword").asText()).get("token").asText();
        String sEmail = "exam-s-" + UUID.randomUUID() + "@test.local";
        JsonNode s = json.readTree(mvc.perform(post("/api/faculty/mentees").header("Authorization", "Bearer " + mentor)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Exam Student\",\"email\":\"" + sEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        return login(sEmail, s.get("temporaryPassword").asText()).get("token").asText();
    }

    private JsonNode dashboard(String token) throws Exception {
        return json.readTree(mvc.perform(get("/api/me/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private static JsonNode byCode(JsonNode topics, String code) {
        for (JsonNode t : topics) if (code.equals(t.get("code").asText())) return t;
        return null;
    }

    @Test
    void examTopicsAreListedAndPractisedButNeverChangeReadiness() throws Exception {
        String st = studentToken();

        // The five exam topics exist, are marked, and are visible to a student.
        JsonNode topics = json.readTree(mvc.perform(get("/api/topics").header("Authorization", "Bearer " + st))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        for (String code : List.of("gate", "quant", "eng", "gk", "bankaw")) {
            assertThat(byCode(topics, code)).as(code).isNotNull();
            assertThat(byCode(topics, code).get("examPrep").asBoolean()).as(code).isTrue();
        }
        assertThat(byCode(topics, "ai").get("examPrep").asBoolean()).isFalse();
        assertThat(byCode(topics, "c").get("examPrep").asBoolean()).isFalse();

        JsonNode before = dashboard(st);
        assertThat(before.get("readiness").asInt()).isZero();

        // Score 100% on a scored GATE level test.
        long gateId = byCode(topics, "gate").get("id").asLong();
        JsonNode quiz = json.readTree(mvc.perform(get("/api/topics/" + gateId + "/quiz").param("level", "BEGINNER")
                        .header("Authorization", "Bearer " + st))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        List<String> parts = new ArrayList<>();
        for (JsonNode q : quiz.get("questions")) {
            Question real = questions.findById(q.get("id").asLong()).orElseThrow();
            parts.add("{\"questionId\":%d,\"selectedIndex\":%d}".formatted(real.getId(), real.getCorrectIndex()));
        }
        mvc.perform(post("/api/topics/" + gateId + "/attempts").header("Authorization", "Bearer " + st)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[" + String.join(",", parts) + "],\"level\":\"BEGINNER\"}"))
                .andExpect(status().isCreated());

        // The attempt is recorded and shown, but the placement figures did not move.
        JsonNode after = dashboard(st);
        assertThat(byCode(after.get("topics"), "gate").get("latestPercent").asInt()).isPositive();
        assertThat(after.get("readiness").asInt()).isEqualTo(before.get("readiness").asInt());
        assertThat(after.get("technicalPercent").asInt()).isEqualTo(before.get("technicalPercent").asInt());
        assertThat(after.get("softSkillsPercent").asInt()).isEqualTo(before.get("softSkillsPercent").asInt());
        assertThat(after.get("nextSuggestedTopicCode").asText()).isNotIn("gate", "quant", "eng", "gk", "bankaw");
    }
}
