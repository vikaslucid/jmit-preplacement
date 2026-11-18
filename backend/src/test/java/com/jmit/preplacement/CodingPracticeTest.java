package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.service.RunnerClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Coding practice with a fake runner (no compilers needed): hidden cases stay hidden, verdicts are decided correctly,
 * only students can submit, and staff can add problems. The real runner is exercised by tools/runner-selftest.sh.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:coding;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CodingPracticeTest {

    /** "CORRECT" in the code passes, "WRONG" fails the last case, "SLOW" times out on case 2, "BOOM" crashes, "COMPILE" does not compile. */
    @TestConfiguration
    static class Fake {
        @Bean @Primary
        RunnerClient fakeRunner() {
            return (lang, code, tests, limit) -> {
                if (code.contains("COMPILE")) return new RunnerClient.Report("error: expected ';'", List.of());
                List<RunnerClient.Outcome> out = new ArrayList<>();
                for (int i = 0; i < tests.size(); i++) {
                    String st = "OK";
                    if (code.contains("WRONG") && i == tests.size() - 1) st = "WRONG_ANSWER";
                    if (code.contains("BOOM") && i == 0) st = "RUNTIME_ERROR";
                    if (code.contains("SLOW") && i == 1) { out.add(new RunnerClient.Outcome("TIME_LIMIT", 2000, "", "")); break; }
                    out.add(new RunnerClient.Outcome(st, 5, "out" + i, ""));
                }
                return new RunnerClient.Report(null, out);
            };
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String studentToken() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123").get("token").asText();
        String mEmail = "cp-m-" + UUID.randomUUID() + "@test.local";
        JsonNode m = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Code Mentor\",\"email\":\"" + mEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String mentor = login(mEmail, m.get("temporaryPassword").asText()).get("token").asText();
        String sEmail = "cp-s-" + UUID.randomUUID() + "@test.local";
        JsonNode s = json.readTree(mvc.perform(post("/api/faculty/mentees").header("Authorization", "Bearer " + mentor)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Code Student\",\"email\":\"" + sEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        return login(sEmail, s.get("temporaryPassword").asText()).get("token").asText();
    }

    private JsonNode call(String token, String path, String body, int expect) throws Exception {
        return json.readTree(mvc.perform(post(path).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expect)).andReturn().getResponse().getContentAsString());
    }

    private String code(String lang, String code) throws Exception {
        return json.writeValueAsString(java.util.Map.of("language", lang, "code", code));
    }

    @Test
    void verdictsHiddenCasesAndWhoMaySubmit() throws Exception {
        String st = studentToken();
        JsonNode list = json.readTree(mvc.perform(get("/api/coding/problems").header("Authorization", "Bearer " + st))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(list.size()).isGreaterThanOrEqualTo(64);                   // starter + B.Tech packs were seeded
        long id = list.get(0).get("id").asLong();

        JsonNode detail = json.readTree(mvc.perform(get("/api/coding/problems/" + id).header("Authorization", "Bearer " + st))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(detail.get("samples").size()).isEqualTo(1);                // only the sample, never hidden cases
        assertThat(detail.toString()).doesNotContain("hidden");

        JsonNode ok = call(st, "/api/coding/problems/" + id + "/submit", code("python", "# CORRECT"), 200);
        assertThat(ok.get("verdict").asText()).isEqualTo("ACCEPTED");
        assertThat(ok.get("passed").asInt()).isEqualTo(ok.get("total").asInt());
        boolean sawHidden = false;
        for (JsonNode c : ok.get("cases")) {
            if (c.get("hidden").asBoolean()) {
                sawHidden = true;
                assertThat(c.get("input").isNull()).isTrue();                  // hidden cases reveal nothing
                assertThat(c.get("expected").isNull()).isTrue();
                assertThat(c.get("output").isNull()).isTrue();
            }
        }
        assertThat(sawHidden).isTrue();

        assertThat(call(st, "/api/coding/problems/" + id + "/submit", code("python", "# WRONG"), 200).get("verdict").asText()).isEqualTo("WRONG_ANSWER");
        assertThat(call(st, "/api/coding/problems/" + id + "/submit", code("python", "# SLOW"), 200).get("verdict").asText()).isEqualTo("TIME_LIMIT");
        assertThat(call(st, "/api/coding/problems/" + id + "/submit", code("python", "# BOOM"), 200).get("verdict").asText()).isEqualTo("RUNTIME_ERROR");
        JsonNode ce = call(st, "/api/coding/problems/" + id + "/submit", code("c", "COMPILE"), 200);
        assertThat(ce.get("verdict").asText()).isEqualTo("COMPILE_ERROR");
        assertThat(ce.get("compileError").asText()).contains("expected");

        // Run uses the sample only and saves nothing
        JsonNode run = call(st, "/api/coding/problems/" + id + "/run", code("python", "# CORRECT"), 200);
        assertThat(run.get("total").asInt()).isEqualTo(1);
        assertThat(run.get("submissionId").isNull()).isTrue();

        // history and solved flag
        JsonNode mine = json.readTree(mvc.perform(get("/api/coding/problems/" + id + "/submissions").header("Authorization", "Bearer " + st))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(mine.size()).isEqualTo(5);
        JsonNode after = json.readTree(mvc.perform(get("/api/coding/problems").header("Authorization", "Bearer " + st))
                .andReturn().getResponse().getContentAsString());
        assertThat(after.get(0).get("solved").asBoolean()).isTrue();

        // bad input
        call(st, "/api/coding/problems/" + id + "/submit", code("ruby", "puts 1"), 400);
        call(st, "/api/coding/problems/" + id + "/submit", code("java", "public class Foo {}"), 400);

        // staff run but cannot submit; students cannot add problems
        String admin = login("faculty@test.local", "Faculty-Test-123").get("token").asText();
        call(admin, "/api/coding/problems/" + id + "/submit", code("python", "# CORRECT"), 403);
        call(admin, "/api/coding/problems/" + id + "/run", code("python", "# CORRECT"), 200);
        call(st, "/api/faculty/coding/problems", "{}", 403);
    }

    @Test
    void staffAddsAProblemAndStudentsSeeIt() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123").get("token").asText();
        String st = studentToken();
        String body = json.writeValueAsString(java.util.Map.of("title", "Double It " + UUID.randomUUID(), "statement", "Print 2n.",
                "difficulty", "EASY", "tests", List.of(
                        java.util.Map.of("input", "2\n", "expected", "4", "hidden", false),
                        java.util.Map.of("input", "5\n", "expected", "10", "hidden", true))));
        JsonNode made = call(admin, "/api/faculty/coding/problems", body, 201);
        long id = made.get("id").asLong();
        assertThat(json.readTree(mvc.perform(get("/api/coding/problems").header("Authorization", "Bearer " + st))
                .andReturn().getResponse().getContentAsString()).toString()).contains("Double It");

        // a problem needs a sample and at least one more case
        call(admin, "/api/faculty/coding/problems", json.writeValueAsString(java.util.Map.of("title", "Bad", "statement", "x",
                "tests", List.of(java.util.Map.of("input", "1", "expected", "1", "hidden", true)))), 400);

        // hide it: students no longer see it
        mvc.perform(put("/api/faculty/coding/problems/" + id + "/active?value=false").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());
        mvc.perform(get("/api/coding/problems/" + id).header("Authorization", "Bearer " + st)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/faculty/coding/problems/" + id).header("Authorization", "Bearer " + admin)).andExpect(status().isNoContent());
    }
}
