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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Whole-college rules: the default BCA department exists after migration, every staff screen is limited to the
 * caller's own department, topics are shared or per-department, and notices can target a department.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:deptiso;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DepartmentIsolationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    private static String bearer(String t) { return "Bearer " + t; }

    private JsonNode send(String path, String token, String body, int status) throws Exception {
        String res = mvc.perform(post(path)
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(status)).andReturn().getResponse().getContentAsString();
        return res.isBlank() ? null : json.readTree(res);
    }

    private JsonNode read(String path, String token) throws Exception {
        return json.readTree(mvc.perform(get(path)
                .header("Authorization", bearer(token))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    /** Creates an HOD for a department; returns {id, token}. */
    private String[] hodOf(String admin, long deptId) throws Exception {
        String email = "hod-" + UUID.randomUUID() + "@test.local";
        JsonNode c = send("/api/hod/mentors", admin, "{\"name\":\"HOD\",\"email\":\"" + email
                + "\",\"viewOnly\":true,\"departmentId\":" + deptId + "}", 201);
        return new String[]{c.get("id").asText(), login(email, c.get("temporaryPassword").asText())};
    }

    private String[] mentorOf(String hod) throws Exception {
        String email = "m-" + UUID.randomUUID() + "@test.local";
        JsonNode c = send("/api/hod/mentors", hod, "{\"name\":\"Mentor\",\"email\":\"" + email + "\"}", 201);
        return new String[]{c.get("id").asText(), login(email, c.get("temporaryPassword").asText())};
    }

    /** Mentor adds a student; returns {id, email, token}. The temporary password is the first-login password. */
    private String[] studentOf(String mentor) throws Exception {
        String email = "s-" + UUID.randomUUID() + "@test.local";
        JsonNode c = send("/api/faculty/mentees", mentor, "{\"name\":\"Stu\",\"email\":\"" + email + "\",\"batch\":\"B1\"}", 201);
        return new String[]{c.get("studentId").asText(), email, login(email, c.get("temporaryPassword").asText())};
    }

    @Test
    void departmentsKeepEachHodsDataApartAndTopicsAreSharedOrPerDepartment() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123");

        // after migration the one department is BCA; the Admin makes a second one
        JsonNode first = read("/api/hod/departments", admin);
        assertThat(first.get(0).get("code").asText()).isEqualTo("BCA");     // the migration's default, listed first by name
        long bca = first.get(0).get("id").asLong();
        long bba = send("/api/hod/departments", admin, "{\"code\":\"bba\",\"name\":\"Business Administration\"}", 201).get("id").asLong();
        send("/api/hod/departments", admin, "{\"code\":\"BBA\",\"name\":\"Other\"}", 409);           // duplicate code

        String[] hodBca = hodOf(admin, bca);
        String[] hodBba = hodOf(admin, bba);
        // an HOD cannot create or see departments other than their own
        send("/api/hod/departments", hodBca[1], "{\"code\":\"X1\",\"name\":\"X\"}", 403);
        assertThat(read("/api/hod/departments", hodBca[1])).hasSize(1);

        String[] mBca = mentorOf(hodBca[1]);
        String[] mBba = mentorOf(hodBba[1]);
        String[] sBca = studentOf(mBca[1]);
        String[] sBba = studentOf(mBba[1]);

        // each HOD sees only their own students and mentors
        assertThat(read("/api/hod/cohort", hodBca[1]).get("students")).extracting(n -> n.get("id").asText())
                .contains(sBca[0]).doesNotContain(sBba[0]);
        assertThat(read("/api/hod/mentors", hodBba[1])).extracting(n -> n.get("id").asText())
                .contains(mBba[0]).doesNotContain(mBca[0]);
        // the Admin sees everyone, and can narrow to one department
        assertThat(read("/api/hod/cohort", admin).get("students")).extracting(n -> n.get("id").asText())
                .contains(sBca[0], sBba[0]);
        assertThat(read("/api/hod/cohort?departmentId=" + bba, admin).get("students")).extracting(n -> n.get("id").asText())
                .contains(sBba[0]).doesNotContain(sBca[0]);

        // another department's student is invisible: detail, reminder, password reset, edit, delete, reassign all say 404
        mvc.perform(get("/api/hod/students/" + sBba[0] + "/detail").header("Authorization", bearer(hodBca[1]))).andExpect(status().isNotFound());
        send("/api/hod/students/" + sBba[0] + "/nudge", hodBca[1], "{}", 404);
        send("/api/hod/users/" + sBba[0] + "/password-reset", hodBca[1], "{}", 404);
        mvc.perform(put("/api/hod/users/" + sBba[0]).header("Authorization", bearer(hodBca[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"email\":\"x@test.local\"}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/hod/students/" + sBba[0]).header("Authorization", bearer(hodBca[1]))).andExpect(status().isNotFound());
        mvc.perform(put("/api/hod/students/" + sBba[0] + "/mentor").header("Authorization", bearer(hodBca[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":" + mBca[0] + "}")).andExpect(status().isNotFound());
        // and a same-department student cannot be given to another department's mentor
        mvc.perform(put("/api/hod/students/" + sBca[0] + "/mentor").header("Authorization", bearer(hodBca[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":" + mBba[0] + "}")).andExpect(status().isNotFound());
        // the audit trail spans departments, so only the Admin reads it
        mvc.perform(get("/api/hod/audit").header("Authorization", bearer(hodBca[1]))).andExpect(status().isForbidden());

        // topics: the BCA technical topics belong to BCA, so a BBA student does not see them; soft skills are shared
        JsonNode bcaTopics = read("/api/topics", sBca[2]);
        JsonNode bbaTopics = read("/api/topics", sBba[2]);
        assertThat(bcaTopics.toString()).contains("\"code\":\"c\"");
        assertThat(bbaTopics.toString()).doesNotContain("\"code\":\"c\"");
        assertThat(bbaTopics.size()).isGreaterThan(0);                       // the shared non-technical topics
        long cId = 0;
        for (JsonNode t : bcaTopics) if ("c".equals(t.get("code").asText())) cId = t.get("id").asLong();
        mvc.perform(get("/api/topics/" + cId).header("Authorization", bearer(sBba[2]))).andExpect(status().isNotFound());
        mvc.perform(get("/api/topics/" + cId + "/quiz").param("level", "BEGINNER").header("Authorization", bearer(sBba[2])))
                .andExpect(status().isNotFound());
        // a BBA mentor cannot manage questions of a BCA topic
        mvc.perform(get("/api/faculty/questions").param("topicId", String.valueOf(cId)).header("Authorization", bearer(mBba[1])))
                .andExpect(status().isNotFound());

        // an HOD adds a topic for their own department only; it is invisible to the other department
        JsonNode topic = send("/api/hod/topics", hodBba[1], "{\"code\":\"marketing-basics\",\"name\":\"Marketing basics\",\"track\":\"TECHNICAL\"}", 201);
        assertThat(topic.get("department").asText()).isEqualTo("BBA");
        assertThat(read("/api/topics", sBba[2]).toString()).contains("marketing-basics");
        assertThat(read("/api/topics", sBca[2]).toString()).doesNotContain("marketing-basics");
        send("/api/hod/topics", hodBba[1], "{\"code\":\"soft-x\",\"name\":\"Soft\",\"track\":\"SOFT_SKILLS\"}", 403);

        // notices: an HOD's notice reaches only their department; the Admin's reaches everyone
        send("/api/notices", hodBba[1], "{\"title\":\"BBA drive\",\"company\":\"Acme\",\"details\":\"d\"}", 201);
        send("/api/notices", admin, "{\"title\":\"All drive\",\"company\":\"Globex\",\"details\":\"d\"}", 201);
        assertThat(read("/api/notices", sBba[2]).toString()).contains("BBA drive").contains("All drive");
        assertThat(read("/api/notices", sBca[2]).toString()).doesNotContain("BBA drive").contains("All drive");

        // moving a student to another department drops their old-department mentor; only the Admin may move people
        mvc.perform(put("/api/hod/users/" + sBca[0] + "/department").header("Authorization", bearer(hodBca[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"departmentId\":" + bba + "}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/hod/users/" + sBca[0] + "/department").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"departmentId\":" + bba + "}")).andExpect(status().isNoContent());
        assertThat(read("/api/hod/cohort", hodBba[1]).get("students")).extracting(n -> n.get("id").asText()).contains(sBca[0]);
        assertThat(read("/api/hod/cohort", hodBca[1]).get("students")).extracting(n -> n.get("id").asText()).doesNotContain(sBca[0]);

        // a department with people cannot be deleted
        mvc.perform(delete("/api/hod/departments/" + bba).header("Authorization", bearer(admin))).andExpect(status().isConflict());
    }

    @Test
    void departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123");
        long bca = read("/api/hod/departments", admin).get(0).get("id").asLong();
        long eco = send("/api/hod/departments", admin, "{\"code\":\"ECO\",\"name\":\"Economics\"}", 201).get("id").asLong();
        String[] hod = hodOf(admin, bca);
        String[] other = hodOf(admin, eco);
        String[] mentor = mentorOf(hod[1]);
        String[] stranger = mentorOf(other[1]);
        String[] student = studentOf(mentor[1]);

        // a mentor cannot nominate themselves; an HOD cannot nominate in another department
        mvc.perform(put("/api/hod/users/" + mentor[0] + "/department-admin").header("Authorization", bearer(mentor[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"admin\":true}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/hod/users/" + stranger[0] + "/department-admin").header("Authorization", bearer(hod[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"admin\":true}")).andExpect(status().isNotFound());

        // the HOD nominates a mentor of their own department; the new admin works at once and the mentor's student is unassigned
        mvc.perform(put("/api/hod/users/" + mentor[0] + "/department-admin").header("Authorization", bearer(hod[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"admin\":true}")).andExpect(status().isNoContent());
        assertThat(read("/api/hod/cohort", mentor[1]).get("students")).extracting(n -> n.get("id").asText()).contains(student[0]);
        mvc.perform(get("/api/hod/mentors").header("Authorization", bearer(mentor[1]))).andExpect(status().isOk());
        // an HOD cannot step down themselves, the super admin can reverse it
        mvc.perform(put("/api/hod/users/" + hod[0] + "/department-admin").header("Authorization", bearer(hod[1]))
                .contentType(MediaType.APPLICATION_JSON).content("{\"admin\":false}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/hod/users/" + mentor[0] + "/department-admin").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"admin\":false}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/hod/mentors").header("Authorization", bearer(mentor[1]))).andExpect(status().isForbidden());
    }

    @Test
    void placementsAreRecordedAndSeenOnlyWithinScopeAndStudentsSeeOnlyTheirOwn() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123");
        long bca = read("/api/hod/departments", admin).get(0).get("id").asLong();
        long law = send("/api/hod/departments", admin, "{\"code\":\"LAW\",\"name\":\"Law School\"}", 201).get("id").asLong();
        String[] hodA = hodOf(admin, bca);
        String[] hodB = hodOf(admin, law);
        String[] mA = mentorOf(hodA[1]);
        String[] mB = mentorOf(hodB[1]);
        String[] sA = studentOf(mA[1]);
        String[] sB = studentOf(mB[1]);

        // the mentor records an offer for their own student; a mentor of another department cannot
        send("/api/placements", mA[1], "{\"studentEmail\":\"" + sA[1] + "\",\"company\":\"Acme\",\"packageLpa\":4.5}", 201);
        send("/api/placements", mB[1], "{\"studentEmail\":\"" + sA[1] + "\",\"company\":\"Evil\"}", 404);
        send("/api/placements", sA[2], "{\"studentEmail\":\"" + sA[1] + "\",\"company\":\"Self\"}", 403);
        send("/api/placements", hodB[1], "{\"studentEmail\":\"" + sB[1] + "\",\"company\":\"Globex\",\"packageLpa\":6}", 201);

        assertThat(read("/api/placements", hodA[1]).toString()).contains("Acme").doesNotContain("Globex");
        assertThat(read("/api/placements", admin).toString()).contains("Acme").contains("Globex");
        assertThat(read("/api/placements", sA[2]).toString()).contains("Acme");        // a student sees their own offers
        assertThat(read("/api/placements", sB[2]).toString()).doesNotContain("Acme");

        // numbers: an HOD gets only their department, the Admin gets every department and a college total
        assertThat(read("/api/hod/placements/stats", hodA[1]).get("departments")).hasSize(1);
        assertThat(read("/api/hod/placements/stats", admin).get("departments").size()).isGreaterThanOrEqualTo(2);
        assertThat(read("/api/hod/placements/stats", admin).get("total").get("placedStudents").asInt()).isGreaterThanOrEqualTo(2);
    }
}
