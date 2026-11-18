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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Bulk adding students, and the forced change of a temporary password at first login. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:enrol;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnrolmentTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode loginBody(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void bulkAddReportsEachLineAndTemporaryPasswordsMustBeChanged() throws Exception {
        String admin = loginBody("faculty@test.local", "Faculty-Test-123").get("token").asText();
        String mEmail = "bulk-m-" + UUID.randomUUID() + "@test.local";
        JsonNode m = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Bulk Mentor\",\"email\":\"" + mEmail + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        // a mentor created by staff must also change the temporary password
        JsonNode mLogin = loginBody(mEmail, m.get("temporaryPassword").asText());
        assertThat(mLogin.get("user").get("passwordChangeNeeded").asBoolean()).isTrue();
        String mentor = mLogin.get("token").asText();

        String a = "a-" + UUID.randomUUID() + "@test.local";
        String b = "b-" + UUID.randomUUID() + "@test.local";
        String text = "Name,Email,Batch\n" + "Asha Rani," + a + ",BCA-2026\n" + "Bhavya\t" + b + "\tBCA-2026\n"
                + "Asha Again," + a + ",BCA-2026\n" + ",nobody-" + UUID.randomUUID() + "@test.local,\n\n";
        JsonNode r = json.readTree(mvc.perform(post("/api/faculty/mentees/bulk").header("Authorization", "Bearer " + mentor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("text", text, "sendWelcome", true))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(r.get("created").asInt()).isEqualTo(2);
        assertThat(r.get("failed").asInt()).isEqualTo(2);           // the repeated email and the line with no name
        assertThat(r.get("emailsQueued").asInt()).isEqualTo(2);
        assertThat(r.get("rows").get(0).get("status").asText()).isEqualTo("created");
        assertThat(r.get("rows").get(2).get("status").asText()).isEqualTo("failed");

        // the new student signs in with the temporary password, is told to change it, and then is not asked again
        String temp = r.get("rows").get(0).get("temporaryPassword").asText();
        JsonNode first = loginBody(a, temp);
        assertThat(first.get("user").get("passwordChangeNeeded").asBoolean()).isTrue();
        mvc.perform(put("/api/auth/password").header("Authorization", "Bearer " + first.get("token").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + temp + "\",\"newPassword\":\"My-Own-Pass-77\"}"))
                .andExpect(status().isNoContent());
        assertThat(loginBody(a, "My-Own-Pass-77").get("user").get("passwordChangeNeeded").asBoolean()).isFalse();

        // too many lines at once is refused
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 301; i++) big.append("N").append(i).append(",n").append(i).append("@test.local\n");
        mvc.perform(post("/api/faculty/mentees/bulk").header("Authorization", "Bearer " + mentor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("text", big.toString())))).andExpect(status().isBadRequest());
    }
}
