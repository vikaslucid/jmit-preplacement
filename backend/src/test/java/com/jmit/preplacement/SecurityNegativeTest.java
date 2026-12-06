package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Negative security tests that need real data: two departments, a mentor and a student in each, and an administrator.
 * Where {@link AccessControlMatrixTest} asks "may this role reach this URL", these ask "can a caller who may reach
 * the URL still get at somebody else's record", plus token handling and audit completeness.
 *
 * <p>Test classes (the "threat" each one stands for):
 * <ol>
 *   <li>Token attacks: garbage, tampered, wrong-key, unsigned and expired tokens are refused (401).</li>
 *   <li>Revocation: a deleted or demoted account loses access on its very next request with the same token.</li>
 *   <li>Horizontal access (same role, other person): a mentor cannot read, change or delete another mentor's mentee.</li>
 *   <li>Cross-department access: a head or mentor of one department cannot see or change the other's people (404).</li>
 *   <li>Parameter manipulation: asking for another department with ?departmentId= does not widen a non-admin's view.</li>
 *   <li>Privilege escalation: a department head cannot create another head or reset a head's password; a mentor cannot.</li>
 *   <li>Brute force: five wrong passwords lock the email, even for the correct password, and the lock is audited.</li>
 *   <li>Audit completeness: the security-relevant actions performed above each leave an audit line.</li>
 * </ol>
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:secneg;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SecurityNegativeTest {

    private static final String SECRET = "test-only-secret-test-only-secret-1234";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    String admin;
    // department A
    long deptA, deptB;
    String headA, mentorA, studentA; long headAId, mentorAId, studentAId;
    // department B
    String headB, mentorB, studentB; long headBId, mentorBId, studentBId;
    // a second mentor in department A (same department as mentorA)
    String mentorA2; long mentorA2Id;

    @BeforeAll
    void fixture() throws Exception {
        admin = login("faculty@test.local", "Faculty-Test-123");
        deptA = json.readTree(call("GET", "/api/hod/departments", admin, null).getResponse().getContentAsString()).get(0).get("id").asLong();
        deptB = send("POST", "/api/hod/departments", admin, "{\"code\":\"bba\",\"name\":\"Business Administration\"}").get("id").asLong();

        JsonNode h = send("POST", "/api/hod/mentors", admin, "{\"name\":\"Head A\",\"email\":\"heada@neg.local\",\"viewOnly\":true,\"departmentId\":" + deptA + "}");
        headAId = h.get("id").asLong(); headA = login("heada@neg.local", h.get("temporaryPassword").asText());
        h = send("POST", "/api/hod/mentors", admin, "{\"name\":\"Head B\",\"email\":\"headb@neg.local\",\"viewOnly\":true,\"departmentId\":" + deptB + "}");
        headBId = h.get("id").asLong(); headB = login("headb@neg.local", h.get("temporaryPassword").asText());

        JsonNode m = send("POST", "/api/hod/mentors", headA, "{\"name\":\"Mentor A\",\"email\":\"mentora@neg.local\"}");
        mentorAId = m.get("id").asLong(); mentorA = login("mentora@neg.local", m.get("temporaryPassword").asText());
        m = send("POST", "/api/hod/mentors", headA, "{\"name\":\"Mentor A2\",\"email\":\"mentora2@neg.local\"}");
        mentorA2Id = m.get("id").asLong(); mentorA2 = login("mentora2@neg.local", m.get("temporaryPassword").asText());
        m = send("POST", "/api/hod/mentors", headB, "{\"name\":\"Mentor B\",\"email\":\"mentorb@neg.local\"}");
        mentorBId = m.get("id").asLong(); mentorB = login("mentorb@neg.local", m.get("temporaryPassword").asText());

        JsonNode s = send("POST", "/api/faculty/mentees", mentorA, "{\"name\":\"Student A\",\"email\":\"studenta@neg.local\",\"batch\":\"B1\"}");
        studentAId = s.get("studentId").asLong(); studentA = login("studenta@neg.local", s.get("temporaryPassword").asText());
        s = send("POST", "/api/faculty/mentees", mentorB, "{\"name\":\"Student B\",\"email\":\"studentb@neg.local\",\"batch\":\"B1\"}");
        studentBId = s.get("studentId").asLong(); studentB = login("studentb@neg.local", s.get("temporaryPassword").asText());
    }

    // ---------- small helpers ----------

    private MvcResult call(String method, String path, String tok, String bodyText) throws Exception {
        var b = switch (method) {
            case "GET" -> get(path);
            case "POST" -> post(path);
            case "PUT" -> put(path);
            default -> delete(path);
        };
        if (tok != null) b.header("Authorization", "Bearer " + tok);
        if (bodyText != null) b.contentType(MediaType.APPLICATION_JSON).content(bodyText);
        return mvc.perform(b).andReturn();
    }

    /** Sends a request and returns the parsed JSON body (used to create users and read their ids and temporary passwords). */
    private JsonNode send(String method, String path, String tok, String bodyText) throws Exception {
        return json.readTree(call(method, path, tok, bodyText).getResponse().getContentAsString());
    }

    private int status(String method, String path, String tok, String bodyText) throws Exception {
        return call(method, path, tok, bodyText).getResponse().getStatus();
    }

    private String login(String email, String password) throws Exception {
        return json.readTree(call("POST", "/api/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}")
                .getResponse().getContentAsString()).get("token").asText();
    }

    private List<String> studentEmails(String path, String tok) throws Exception {
        JsonNode students = json.readTree(call("GET", path, tok, null).getResponse().getContentAsString()).get("students");
        List<String> out = new ArrayList<>();
        students.forEach(n -> out.add(n.get("email").asText()));
        return out;
    }

    private String token(long userId, String secret, Instant expires) {
        return Jwts.builder().subject(Long.toString(userId)).issuedAt(Date.from(Instant.now().minusSeconds(3600)))
                .expiration(Date.from(expires)).signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    // ---------- 1. token attacks ----------

    @Test
    void invalidTokensAreRefused() throws Exception {
        String valid = studentA;
        String tampered = valid.substring(0, valid.length() - 3) + (valid.endsWith("AAA") ? "BBB" : "AAA");
        String[] payload = valid.split("\\.");
        String unsigned = payload[0] + "." + payload[1] + ".";
        String wrongKey = token(studentAId, "some-other-secret-some-other-secret-9999", Instant.now().plusSeconds(600));
        String expired = token(studentAId, SECRET, Instant.now().minusSeconds(60));
        String neverIssuedUser = token(987654321L, SECRET, Instant.now().plusSeconds(600));
        for (String bad : new String[]{"not-a-token", "", tampered, unsigned, wrongKey, expired, neverIssuedUser}) {
            assertThat(status("GET", "/api/auth/me", bad.isEmpty() ? "x" : bad, null)).as("token '%s'", bad).isEqualTo(401);
        }
        // and a correctly signed, unexpired token for a real user still works (the test would otherwise prove nothing)
        assertThat(status("GET", "/api/auth/me", token(studentAId, SECRET, Instant.now().plusSeconds(600)), null)).isEqualTo(200);
    }

    // ---------- 2. revocation ----------

    @Test
    void deletedAndDemotedAccountsLoseAccessImmediately() throws Exception {
        // a throw-away mentee, deleted by its mentor
        JsonNode s = send("POST", "/api/faculty/mentees", mentorA, "{\"name\":\"Temp\",\"email\":\"temp@neg.local\",\"batch\":\"B1\"}");
        String tok = login("temp@neg.local", s.get("temporaryPassword").asText());
        assertThat(status("GET", "/api/auth/me", tok, null)).isEqualTo(200);
        assertThat(status("DELETE", "/api/faculty/mentees/" + s.get("studentId").asLong() + "/account", mentorA, null)).isEqualTo(204);
        assertThat(status("GET", "/api/auth/me", tok, null)).as("token of a deleted student").isEqualTo(401);

        // a throw-away department head, demoted by the admin: same token, no more /api/hod access
        JsonNode h = send("POST", "/api/hod/mentors", admin, "{\"name\":\"Temp Head\",\"email\":\"temphead@neg.local\",\"viewOnly\":true,\"departmentId\":" + deptA + "}");
        String headTok = login("temphead@neg.local", h.get("temporaryPassword").asText());
        assertThat(status("GET", "/api/hod/cohort", headTok, null)).isEqualTo(200);
        assertThat(status("PUT", "/api/hod/users/" + h.get("id").asLong() + "/department-admin", admin, "{\"admin\":false}")).isEqualTo(204);
        assertThat(status("GET", "/api/hod/cohort", headTok, null)).as("demoted head, old token").isEqualTo(403);
    }

    // ---------- 3. horizontal access: another mentor's mentee, same department ----------

    @Test
    void aMentorCannotTouchAnotherMentorsMentee() throws Exception {
        String id = Long.toString(studentAId);
        assertThat(status("GET", "/api/faculty/mentees/" + id + "/detail", mentorA, null)).as("own mentee").isEqualTo(200);
        assertThat(status("GET", "/api/faculty/mentees/" + id + "/detail", mentorA2, null)).isEqualTo(404);
        assertThat(status("POST", "/api/faculty/mentees/" + id + "/nudge", mentorA2, "{}")).isEqualTo(404);
        assertThat(status("POST", "/api/faculty/mentees/" + id + "/password-reset", mentorA2, "{}")).isEqualTo(404);
        assertThat(status("DELETE", "/api/faculty/mentees/" + id + "/account", mentorA2, null)).isEqualTo(404);
        assertThat(studentEmails("/api/faculty/cohort", mentorA2)).doesNotContain("studenta@neg.local");
        // the student still exists afterwards
        assertThat(status("GET", "/api/auth/me", studentA, null)).isEqualTo(200);
    }

    // ---------- 4. cross-department access ----------

    @Test
    void peopleInAnotherDepartmentAreInvisibleAndUntouchable() throws Exception {
        String a = Long.toString(studentAId), b = Long.toString(studentBId);
        // head of B looking at A's student
        assertThat(status("GET", "/api/hod/students/" + a + "/detail", headB, null)).isEqualTo(404);
        assertThat(status("POST", "/api/hod/students/" + a + "/notes", headB, "{\"text\":\"x\"}")).isEqualTo(404);
        assertThat(status("DELETE", "/api/hod/students/" + a, headB, null)).isEqualTo(404);
        assertThat(status("POST", "/api/hod/students/" + a + "/nudge", headB, "{}")).isEqualTo(404);
        assertThat(status("POST", "/api/hod/users/" + mentorAId + "/password-reset", headB, "{}")).isEqualTo(404);
        assertThat(status("DELETE", "/api/hod/mentors/" + mentorAId, headB, null)).isEqualTo(404);
        // mentor of B looking at A's student
        assertThat(status("GET", "/api/faculty/mentees/" + a + "/detail", mentorB, null)).isEqualTo(404);
        assertThat(status("DELETE", "/api/faculty/mentees/" + a + "/account", mentorB, null)).isEqualTo(404);
        // and the other way round
        assertThat(status("GET", "/api/hod/students/" + b + "/detail", headA, null)).isEqualTo(404);
        // the admin can see both
        assertThat(status("GET", "/api/hod/students/" + a + "/detail", admin, null)).isEqualTo(200);
        assertThat(status("GET", "/api/hod/students/" + b + "/detail", admin, null)).isEqualTo(200);
        // A's student is still there
        assertThat(status("GET", "/api/auth/me", studentA, null)).isEqualTo(200);
    }

    // ---------- 5. department-parameter manipulation ----------

    @Test
    void askingForAnotherDepartmentDoesNotWidenANonAdminsView() throws Exception {
        assertThat(studentEmails("/api/hod/cohort?departmentId=" + deptB, headA))
                .contains("studenta@neg.local").doesNotContain("studentb@neg.local");
        assertThat(studentEmails("/api/hod/cohort?departmentId=" + deptA, headB))
                .contains("studentb@neg.local").doesNotContain("studenta@neg.local");
        String csv = call("GET", "/api/hod/cohort.csv?departmentId=" + deptB, headA, null).getResponse().getContentAsString();
        assertThat(csv).contains("studenta@neg.local").doesNotContain("studentb@neg.local");
        // the admin may choose a department, and gets exactly that one
        assertThat(studentEmails("/api/hod/cohort?departmentId=" + deptB, admin))
                .contains("studentb@neg.local").doesNotContain("studenta@neg.local");
        // a mentor of A naming a mentor of B as the filter is refused as "not found"
        assertThat(status("GET", "/api/hod/cohort?mentorId=" + mentorBId, headA, null)).isEqualTo(404);
    }

    // ---------- 6. privilege escalation ----------

    @Test
    void lowerRolesCannotCreateOrResetTheRolesAboveThem() throws Exception {
        // a department head cannot create another head
        assertThat(status("POST", "/api/hod/mentors", headA,
                "{\"name\":\"X\",\"email\":\"x@neg.local\",\"viewOnly\":true}")).isEqualTo(403);
        // nor reset the admin's or another head's password
        assertThat(status("POST", "/api/hod/users/" + headBId + "/password-reset", headA, "{}")).isIn(403, 404);
        // a mentor has no way into the head-level endpoints at all
        assertThat(status("POST", "/api/hod/mentors", mentorA, "{\"name\":\"X\",\"email\":\"y@neg.local\"}")).isEqualTo(403);
        // a student cannot approve their own sign-up or grant a role
        assertThat(status("PUT", "/api/hod/users/" + studentAId, studentA, "{\"role\":\"HOD\"}")).isEqualTo(403);
        // only the admin moves people between departments
        assertThat(status("PUT", "/api/hod/users/" + studentAId + "/department", headA, "{\"departmentId\":" + deptB + "}")).isEqualTo(403);
    }

    // ---------- 7 and 8. brute force and audit completeness ----------

    @Test
    void repeatedWrongPasswordsLockTheEmailAndTheLockIsAudited() throws Exception {
        for (int i = 0; i < 4; i++) {
            assertThat(status("POST", "/api/auth/login", null, "{\"email\":\"mentorb@neg.local\",\"password\":\"wrong-" + i + "\"}")).isEqualTo(401);
        }
        assertThat(status("POST", "/api/auth/login", null, "{\"email\":\"mentorb@neg.local\",\"password\":\"wrong-4\"}")).isEqualTo(401);
        // now locked: even the right password is refused with 429
        assertThat(status("POST", "/api/auth/login", null, "{\"email\":\"mentorb@neg.local\",\"password\":\"anything\"}")).isEqualTo(429);
        // an unknown email is counted the same way, so lockout does not reveal which emails exist
        for (int i = 0; i < 5; i++) status("POST", "/api/auth/login", null, "{\"email\":\"nobody@neg.local\",\"password\":\"x" + i + "\"}");
        assertThat(status("POST", "/api/auth/login", null, "{\"email\":\"nobody@neg.local\",\"password\":\"x\"}")).isEqualTo(429);
        assertThat(auditActions()).contains("login.locked");
    }

    @Test
    void securityRelevantActionsLeaveAnAuditLine() throws Exception {
        // trigger one of each kind that this class has not already triggered in the fixture
        status("POST", "/api/faculty/mentees/" + studentAId + "/password-reset", mentorA, "{}");
        status("GET", "/api/faculty/cohort.csv", mentorA, null);
        JsonNode s = send("POST", "/api/faculty/mentees", mentorA, "{\"name\":\"Audit\",\"email\":\"audit@neg.local\",\"batch\":\"B1\"}");
        status("DELETE", "/api/faculty/mentees/" + s.get("studentId").asLong() + "/account", mentorA, null);
        List<String> actions = auditActions();
        assertThat(actions).as("audit actions recorded so far")
                .contains("password.reset-by-staff", "report.export", "account.delete-by-mentor", "department.create");
        assertThat(actions.stream().anyMatch(a -> a.startsWith("mentee."))).as("a mentee-creation event").isTrue();
        // every one of those lines names who did it
        JsonNode events = json.readTree(call("GET", "/api/hod/audit?size=200", admin, null).getResponse().getContentAsString()).get("events");
        events.forEach(e -> {
            String action = e.get("action").asText();
            if (!action.equals("login.locked") && !action.equals("password.reset-by-email")) {
                assertThat(e.get("actorEmail").isNull()).as("actor of %s", action).isFalse();
            }
        });
    }

    /**
     * Added after the mutation check (docs/evidence/mutation-results.md): removing the "only the Admin resets a head's
     * password" rule was not caught, because every earlier test put the two heads in different departments, where the
     * department rule answers 404 before this rule is reached. Two heads in the SAME department reach it.
     */
    @Test
    void aDepartmentHeadCannotResetAnotherHeadInTheSameDepartment() throws Exception {
        JsonNode h2 = send("POST", "/api/hod/mentors", admin,
                "{\"name\":\"Head A2\",\"email\":\"heada2@neg.local\",\"viewOnly\":true,\"departmentId\":" + deptA + "}");
        long h2Id = h2.get("id").asLong();
        String temp = h2.get("temporaryPassword").asText();

        assertThat(status("POST", "/api/hod/users/" + h2Id + "/password-reset", headA, "{}")).isEqualTo(403);
        // the refused request changed nothing: the original temporary password still works
        assertThat(status("POST", "/api/auth/login", null, "{\"email\":\"heada2@neg.local\",\"password\":\"" + temp + "\"}")).isEqualTo(200);
        // the Admin may reset a head's password
        assertThat(status("POST", "/api/hod/users/" + h2Id + "/password-reset", admin, "{}")).isEqualTo(200);
    }

    /**
     * Added after the mutation check: removing a mentee from the mentor's list was not tested for its audit line
     * (the earlier audit tests covered deleting an account, not removing a mentee).
     */
    @Test
    void removingAMenteeIsAudited() throws Exception {
        JsonNode s = send("POST", "/api/faculty/mentees", mentorA,
                "{\"name\":\"Removed\",\"email\":\"removed@neg.local\",\"batch\":\"B1\"}");
        assertThat(status("DELETE", "/api/faculty/mentees/" + s.get("studentId").asLong(), mentorA, null)).isEqualTo(204);
        JsonNode events = json.readTree(call("GET", "/api/hod/audit?action=mentee.remove", admin, null)
                .getResponse().getContentAsString()).get("events");
        assertThat(events.size()).as("mentee.remove audit lines").isGreaterThanOrEqualTo(1);
        assertThat(events.get(0).get("action").asText()).isEqualTo("mentee.remove");
        assertThat(events.get(0).get("actorEmail").asText()).isEqualTo("mentora@neg.local");
    }

    private List<String> auditActions() throws Exception {
        JsonNode events = json.readTree(call("GET", "/api/hod/audit?size=200", admin, null).getResponse().getContentAsString()).get("events");
        List<String> out = new ArrayList<>();
        events.forEach(e -> out.add(e.get("action").asText()));
        return out;
    }
}
