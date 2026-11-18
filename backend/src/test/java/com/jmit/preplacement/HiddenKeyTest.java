package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** With app.quiz.reveal-scored=HIDE_KEY a scored test marks right or wrong but never reveals the key. */
@SpringBootTest(properties = {"app.quiz.reveal-scored=HIDE_KEY", "spring.datasource.url=jdbc:h2:mem:hidekey;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HiddenKeyTest {

    @Autowired MockMvc mvc;
    @Autowired com.jmit.preplacement.repository.DepartmentRepository departmentRepo;
    @Autowired ObjectMapper json;
    @Autowired com.jmit.preplacement.repository.UserRepository userRepo;

    private long mentorId() {
        return userRepo.findByEmail("hk-mentor@test.local").orElseGet(() -> {
            com.jmit.preplacement.domain.User m = new com.jmit.preplacement.domain.User();
            m.setName("Hidden Mentor");
            m.setEmail("hk-mentor@test.local");
            m.setPasswordHash("not-used");
            m.setRole(com.jmit.preplacement.domain.Role.FACULTY);
            return userRepo.save(m);
        }).getId();
    }

    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    private String student() throws Exception {
        String email = "hk-" + UUID.randomUUID() + "@test.local";
        com.jmit.preplacement.domain.User u = new com.jmit.preplacement.domain.User();
        u.setName("Hidden Key"); u.setEmail(email); u.setPasswordHash(encoder.encode("Student-Pass-123"));
        u.setRole(com.jmit.preplacement.domain.Role.STUDENT); u.setApproved(true); u.setConsentAt(java.time.Instant.now());
        u.setMentor(userRepo.findById(mentorId()).orElseThrow());
        u.setDepartment(departmentRepo.findFirstByOrderByIdAsc().orElseThrow());
        userRepo.save(u);
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Student-Pass-123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("token").asText();
    }

    private JsonNode submit(String token, long topicId, String levelParam, String sectionParam, boolean allWrong) throws Exception {
        String raw = mvc.perform(get("/api/topics/" + topicId + "/quiz")
                .param(levelParam == null ? "unused" : "level", levelParam == null ? "" : levelParam)
                .param(sectionParam == null ? "unused2" : "section", sectionParam == null ? "" : sectionParam)
                .header("Authorization", "Bearer " + token)).andReturn().getResponse().getContentAsString();
        JsonNode quiz = json.readTree(raw);
        assertThat(quiz.has("questions")).as(raw).isTrue();
        StringBuilder answers = new StringBuilder();
        for (JsonNode q : quiz.get("questions")) {
            if (answers.length() > 0) answers.append(',');
            answers.append("{\"questionId\":").append(q.get("id").asLong()).append(",\"selectedIndex\":").append(allWrong ? 9 % 4 : 0).append('}');
        }
        String level = quiz.hasNonNull("level") ? "\"" + quiz.get("level").asText() + "\"" : "null";
        String section = quiz.hasNonNull("section") ? "\"" + quiz.get("section").asText() + "\"" : "null";
        return json.readTree(mvc.perform(post("/api/topics/" + topicId + "/attempts").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[" + answers + "],\"level\":" + level + ",\"section\":" + section + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void scoredTestHidesKeyForWrongAnswersButPracticeStillShowsIt() throws Exception {
        String token = student();
        JsonNode topics = json.readTree(mvc.perform(get("/api/topics").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString());
        long cId = 0;
        for (JsonNode t : topics) if ("c".equals(t.get("code").asText())) cId = t.get("id").asLong();

        JsonNode scored = submit(token, cId, "BEGINNER", null, false);
        int hidden = 0;
        for (JsonNode r : scored.get("review")) {
            if (!r.get("correct").asBoolean()) {
                assertThat(r.get("correctIndex").isNull()).isTrue();
                assertThat(r.get("explanation").isNull()).isTrue();
                hidden++;
            } else {
                assertThat(r.get("correctIndex").isNull()).isFalse();
            }
        }
        assertThat(hidden).isGreaterThan(0);

        JsonNode detail = json.readTree(mvc.perform(get("/api/topics/" + cId).header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString());
        String section = detail.get("sections").get(0).get("name").asText();
        JsonNode practice = submit(token, cId, null, section, true);
        for (JsonNode r : practice.get("review")) {
            assertThat(r.get("correctIndex").isNull()).isFalse();       // practice always shows answers
        }
    }
}
