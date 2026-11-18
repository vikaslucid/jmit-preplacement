package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.domain.Question;
import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.repository.QuestionRepository;
import com.jmit.preplacement.repository.TopicRepository;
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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests through the real security filter, controllers, services and an in-memory database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    /** Replaces real email so tests can read what would have been sent. */
    @org.springframework.boot.test.context.TestConfiguration
    static class MailCapture {
        static final java.util.List<String[]> SENT = new java.util.concurrent.CopyOnWriteArrayList<>();

        @org.springframework.context.annotation.Bean
        @org.springframework.context.annotation.Primary
        com.jmit.preplacement.service.Mailer capturingMailer() {
            return (to, subject, body) -> SENT.add(new String[]{to, subject, body});
        }

        static final java.util.List<String> WHATSAPP = new java.util.concurrent.CopyOnWriteArrayList<>();

        @org.springframework.context.annotation.Bean
        @org.springframework.context.annotation.Primary
        com.jmit.preplacement.service.WhatsAppSender capturingWhatsApp() {
            return (phone, name) -> {
                WHATSAPP.add(phone + "|" + name);
                return com.jmit.preplacement.service.WhatsAppSender.Status.SENT;
            };
        }
    }

    @Autowired MockMvc mvc;
    @Autowired com.jmit.preplacement.repository.DepartmentRepository departmentRepo;
    @Autowired com.jmit.preplacement.repository.UserRepository userRepo;

    /** Every student must pick a mentor at signup, so the tests share one mentor created through the real API. */
    private static volatile Long signupMentor;

    @org.junit.jupiter.api.BeforeEach
    void ensureSignupMentor() throws Exception {
        if (signupMentor == null) {
            signupMentor = createMentor(loginFaculty()).get("id").asLong();
        }
    }
    @Autowired ObjectMapper json;
    @Autowired TopicRepository topics;
    @Autowired QuestionRepository questions;
    @Autowired com.jmit.preplacement.service.ActivityService activityService;

    // ---------- helpers ----------

    private String uniqueEmail() {
        return "student-" + UUID.randomUUID() + "@test.local";
    }

    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    /** Students cannot sign up themselves; this makes an approved, mentor-less student directly and returns a login token. */
    private String registerStudent(String email, String batch) throws Exception {
        makeStudent("Test Student", email, "Password-123", batch, null, true);
        return login(email, "Password-123");
    }

    private com.jmit.preplacement.domain.User makeStudent(String name, String email, String password, String batch,
                                                          Long mentorId, boolean approved) {
        com.jmit.preplacement.domain.User u = new com.jmit.preplacement.domain.User();
        u.setName(name);
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRole(com.jmit.preplacement.domain.Role.STUDENT);
        u.setBatch(batch);
        u.setApproved(approved);
        u.setConsentAt(java.time.Instant.now());
        if (mentorId != null) u.setMentor(userRepo.findById(mentorId).orElseThrow());
        u.setDepartment(departmentRepo.findFirstByOrderByIdAsc().orElseThrow());
        return userRepo.save(u);
    }

    /** Signup now needs a mentor and an approval; this approves and removes the mentor, for tests about other things. */
    private void detach(String email) {
        userRepo.findByEmail(email).ifPresent(u -> { u.setApproved(true); u.setMentor(null); userRepo.save(u); });
    }

    private String login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    private String loginFaculty() throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"faculty@test.local\",\"password\":\"Faculty-Test-123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("token").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    /** A topic without levels (Java: 4 plain questions), used for the original whole-topic quiz tests. */
    private Topic firstTopic() {
        return topics.findByCode("java").orElseThrow();
    }

    private Topic cTopic() {
        return topics.findByCode("c").orElseThrow();
    }

    /** Fetches a quiz and answers every question correctly except the first wrongCount ones. */
    private JsonNode fetchQuiz(String token, Topic t, String query) throws Exception {
        return json.readTree(mvc.perform(get("/api/topics/" + t.getId() + "/quiz" + query)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private String answersFor(JsonNode quiz, int wrongCount, String level, String section) {
        List<String> parts = new ArrayList<>();
        int i = 0;
        for (JsonNode qn : quiz.get("questions")) {
            Question q = questions.findById(qn.get("id").asLong()).orElseThrow();
            int pick = i++ < wrongCount ? (q.getCorrectIndex() + 1) % 4 : q.getCorrectIndex();
            parts.add("{\"questionId\":%d,\"selectedIndex\":%d}".formatted(q.getId(), pick));
        }
        return "{\"answers\":[" + String.join(",", parts) + "]"
                + (level == null ? "" : ",\"level\":\"" + level + "\"")
                + (section == null ? "" : ",\"section\":\"" + section + "\"") + "}";
    }

    /** Builds a Beginner level-test submission with the first 15 Beginner questions (the size of a real level test). The first wrongCount get a wrong option. */
    private String submitBody(Long topicId, int wrongCount) {
        List<Question> qs = questions.findByTopicIdOrderBySortOrderAsc(topicId).stream()
                .filter(q -> q.getDifficulty() == com.jmit.preplacement.domain.Difficulty.BEGINNER).limit(15).toList();
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < qs.size(); i++) {
            Question q = qs.get(i);
            int pick = i < wrongCount ? (q.getCorrectIndex() + 1) % q.getOptions().size() : q.getCorrectIndex();
            parts.add("{\"questionId\":%d,\"selectedIndex\":%d}".formatted(q.getId(), pick));
        }
        return "{\"answers\":[" + String.join(",", parts) + "],\"level\":\"BEGINNER\"}";
    }

    // ---------- seed data ----------

    @Test
    void seedLoadsAllTopicsAndTheQuestionBanks() {
        assertThat(topics.count()).isEqualTo(12);
        assertThat(questions.count()).isGreaterThan(600);
        // every topic must offer all three levels with enough questions for a level test
        for (Topic t : topics.findAll()) {
            var qs = questions.findByTopicIdOrderBySortOrderAsc(t.getId());
            for (var level : com.jmit.preplacement.domain.Difficulty.values()) {
                assertThat(qs.stream().filter(q -> q.getDifficulty() == level).count())
                        .as(t.getCode() + " " + level).isGreaterThanOrEqualTo(9);
            }
        }
        assertThat(questions.findByTopicIdOrderBySortOrderAsc(cTopic().getId())).hasSize(135)
                .allSatisfy(q -> {
                    assertThat(q.getKey()).startsWith("c-");
                    assertThat(q.getOptions()).hasSize(4);
                    assertThat(q.getCorrectIndex()).isBetween(0, 3);
                });
    }

    // ---------- registration and login ----------

    @Test
    void studentsCannotOpenAnAccountThemselvesOnlyStaffCreateThem() throws Exception {
        // the public signup and mentor-list endpoints no longer exist
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Self\",\"email\":\"" + uniqueEmail() + "\",\"password\":\"Password-123\",\"mentorId\":" + signupMentor + ",\"consent\":true}"))
                .andExpect(status().is4xxClientError());
        mvc.perform(get("/api/auth/mentors")).andExpect(status().is4xxClientError());

        // a mentor creates the account (email is case-insensitive) and the student logs in with the temporary password
        JsonNode m = createMentor(loginFaculty());
        String email = "Mixed-" + UUID.randomUUID() + "@Test.Local";
        String res = mvc.perform(post("/api/faculty/mentees").header("Authorization", bearer(m.get("token").asText()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + email + "\",\"name\":\"Case Test\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String temp = json.readTree(res).get("temporaryPassword").asText();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email.toLowerCase() + "\",\"password\":\"" + temp + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("passwordHash"))));
        // the same email cannot be created twice
        mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(loginFaculty()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Dup\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownUserBothGet401() throws Exception {
        String email = uniqueEmail();
        registerStudent(email, null);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@test.local\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- protection ----------

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/api/topics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/topics").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    // ---------- quiz: answer key stays on the server ----------

    @Test
    void quizDoesNotRevealCorrectAnswersOrExplanations() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic t = firstTopic();
        String res = mvc.perform(get("/api/topics/" + t.getId() + "/quiz").param("level", "BEGINNER")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(15))
                .andExpect(jsonPath("$.questions[0].options.length()").value(4))
                .andExpect(jsonPath("$.scored").value(true))
                .andReturn().getResponse().getContentAsString();
        assertThat(res).doesNotContain("correctIndex").doesNotContain("explanation");
    }

    @Test
    void topicDetailIncludesHandoutNotes() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        mvc.perform(get("/api/topics/" + firstTopic().getId()).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes.length()").value(4))
                .andExpect(jsonPath("$.latestPercent").doesNotExist());
    }

    // ---------- grading and progress ----------

    @Test
    void perfectAttemptIsGradedOnTheServerAndShowsOnDashboard() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic t = firstTopic();

        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 0)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(15))
                .andExpect(jsonPath("$.total").value(15))
                .andExpect(jsonPath("$.percent").value(100))
                .andExpect(jsonPath("$.review[0].correct").value(true))
                .andExpect(jsonPath("$.review[0].explanation").isNotEmpty());

        mvc.perform(get("/api/me/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics[1].latestPercent").value(20))   // Beginner 100% = 20 of 100 points
                .andExpect(jsonPath("$.technicalPercent").value(3))        // 20 over 6 technical topics, rounded
                .andExpect(jsonPath("$.softSkillsPercent").value(0))
                .andExpect(jsonPath("$.readiness").value(2))               // 0.6 * 3 rounded
                .andExpect(jsonPath("$.band").value("GETTING_STARTED"))
                .andExpect(jsonPath("$.recentAttempts.length()").value(1));
    }

    @Test
    void wrongAnswersLowerTheScoreAndLatestAttemptWins() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic t = firstTopic();

        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(14))
                .andExpect(jsonPath("$.review[0].correct").value(false));

        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(13));

        mvc.perform(get("/api/me/dashboard").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.topics[1].latestPercent").value(17))   // latest (13 of 15 = 87%, x 20%), not best
                .andExpect(jsonPath("$.recentAttempts.length()").value(2));
    }

    @Test
    void skippedQuestionsCountAsWrong() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic t = firstTopic();
        List<Question> beginner = questions.findByTopicIdOrderBySortOrderAsc(t.getId()).stream()
                .filter(q -> q.getDifficulty() == com.jmit.preplacement.domain.Difficulty.BEGINNER).limit(15).toList();
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < beginner.size(); i++) {      // the first five are skipped (-1), the rest correct
            Question q = beginner.get(i);
            parts.add("{\"questionId\":%d,\"selectedIndex\":%d}".formatted(q.getId(), i < 5 ? -1 : q.getCorrectIndex()));
        }
        String body = "{\"answers\":[" + String.join(",", parts) + "],\"level\":\"BEGINNER\"}";
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(10))
                .andExpect(jsonPath("$.total").value(15))
                .andExpect(jsonPath("$.review[0].selectedIndex").doesNotExist());
    }

    @Test
    void badSubmissionsAreRejected() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic t = firstTopic();
        Question first = questions.findByTopicIdOrderBySortOrderAsc(t.getId()).get(0);

        // question id that is not in this topic
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":999999,\"selectedIndex\":0}],\"level\":\"BEGINNER\"}"))
                .andExpect(status().isBadRequest());
        // option index out of range
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":%d,\"selectedIndex\":9}],\"level\":\"BEGINNER\"}".formatted(first.getId())))
                .andExpect(status().isBadRequest());
        // same question twice
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":%1$d,\"selectedIndex\":0},{\"questionId\":%1$d,\"selectedIndex\":1}],\"level\":\"BEGINNER\"}"
                                .formatted(first.getId())))
                .andExpect(status().isBadRequest());
        // empty answers
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"answers\":[]}"))
                .andExpect(status().isBadRequest());
        // unknown topic
        mvc.perform(get("/api/topics/999999/quiz").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentsOnlySeeTheirOwnProgress() throws Exception {
        String a = registerStudent(uniqueEmail(), null);
        String b = registerStudent(uniqueEmail(), null);
        Topic t = firstTopic();
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(a))
                .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 0))).andExpect(status().isCreated());
        mvc.perform(get("/api/me/dashboard").header("Authorization", bearer(b)))
                .andExpect(jsonPath("$.topics[1].latestPercent").doesNotExist())
                .andExpect(jsonPath("$.recentAttempts.length()").value(0));
    }

    // ---------- faculty cohort ----------

    @Test
    void studentCannotOpenFacultyEndpoints() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/faculty/cohort")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/hod/cohort").header("Authorization", bearer(token))).andExpect(status().isForbidden());
    }

    @Test
    void hodSeesAllStudentsWithScoresAndCanFilter() throws Exception {
        String batch = "BCA-" + UUID.randomUUID().toString().substring(0, 8);
        String email = uniqueEmail();
        String token = registerStudent(email, batch);
        Topic t = firstTopic();
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 0))).andExpect(status().isCreated());

        String faculty = loginFaculty();

        mvc.perform(get("/api/hod/cohort").param("batch", batch).header("Authorization", bearer(faculty)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.length()").value(1))
                .andExpect(jsonPath("$.students[0].email").value(email))
                .andExpect(jsonPath("$.students[0].topicsTried").value(1))
                .andExpect(jsonPath("$.students[0].technicalPercent").value(3))
                .andExpect(jsonPath("$.bandCounts.GETTING_STARTED").value(1))
                .andExpect(jsonPath("$.weakestTopicsFirst.length()").value(12));

        // the student is "getting started", so filtering for INTERVIEW_READY must hide them
        mvc.perform(get("/api/hod/cohort").param("batch", batch).param("band", "INTERVIEW_READY")
                        .header("Authorization", bearer(faculty)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.length()").value(0))
                .andExpect(jsonPath("$.bandCounts.GETTING_STARTED").value(1));

        // all students without a batch filter include this one
        mvc.perform(get("/api/hod/cohort").header("Authorization", bearer(faculty)))
                .andExpect(jsonPath("$.students[*].email", hasItem(email)));
    }

    @Test
    void invalidCohortParametersGet400() throws Exception {
        String faculty = loginFaculty();
        mvc.perform(get("/api/faculty/cohort").param("band", "NOPE").header("Authorization", bearer(faculty)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/faculty/cohort").param("sort", "random").header("Authorization", bearer(faculty)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void weakestTopicIsAveragedOverStudentsWhoTriedIt() throws Exception {
        String batch = "BCA-" + UUID.randomUUID().toString().substring(0, 8);
        String token = registerStudent(uniqueEmail(), batch);
        Topic t = firstTopic();
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 2))).andExpect(status().isCreated());

        JsonNode cohort = json.readTree(mvc.perform(get("/api/hod/cohort").param("batch", batch)
                        .header("Authorization", bearer(loginFaculty())))
                .andReturn().getResponse().getContentAsString());
        int avg = -1;
        for (JsonNode n : cohort.get("weakestTopicsFirst")) {
            if (n.get("code").asText().equals(t.getCode())) {
                avg = n.get("averagePercent").asInt();
            }
        }
        assertThat(avg).isEqualTo(17);   // 13 of 15 = 87% on Beginner, worth 20% of the topic
    }

    // ---------- levels and sections (C bank) ----------

    @Test
    void cTopicDetailListsThreeLevelsAndThirteenSections() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        mvc.perform(get("/api/topics/" + cTopic().getId()).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionCount").value(135))
                .andExpect(jsonPath("$.levels.length()").value(3))
                .andExpect(jsonPath("$.levels[0].level").value("BEGINNER"))
                .andExpect(jsonPath("$.levels[0].questionCount").value(45))
                .andExpect(jsonPath("$.levels[0].latestPercent").doesNotExist())
                .andExpect(jsonPath("$.sections.length()").value(15))
                .andExpect(jsonPath("$.sections[0].name").value("Basics & Data Types"))
                .andExpect(jsonPath("$.sections[0].questionCount").value(9));
    }

    @Test
    void levelQuizIsARandomSampleOfThatLevelWithoutAnswers() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        String res = mvc.perform(get("/api/topics/" + cTopic().getId() + "/quiz").param("level", "BEGINNER")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(15))
                .andExpect(jsonPath("$.scored").value(true))
                .andExpect(jsonPath("$.questions[*].level", org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("BEGINNER"))))
                .andReturn().getResponse().getContentAsString();
        assertThat(res).doesNotContain("correctIndex").doesNotContain("explanation");
    }

    @Test
    void levelTestsAreScoredAndWeightedIntoTheTopicPercent() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();

        JsonNode beginner = fetchQuiz(token, c, "?level=BEGINNER");
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(answersFor(beginner, 0, "BEGINNER", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(15))
                .andExpect(jsonPath("$.total").value(15))
                .andExpect(jsonPath("$.scored").value(true));

        // Beginner 100% is worth 20 of the topic's 100 points; the other levels count as 0 for now.
        mvc.perform(get("/api/topics/" + c.getId()).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.latestPercent").value(20))
                .andExpect(jsonPath("$.levels[0].latestPercent").value(100))
                .andExpect(jsonPath("$.levels[2].latestPercent").doesNotExist());

        JsonNode advanced = fetchQuiz(token, c, "?level=ADVANCED");
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(answersFor(advanced, 0, "ADVANCED", null)))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/me/dashboard").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.topics[0].code").value("c"))
                .andExpect(jsonPath("$.topics[0].latestPercent").value(70));   // 20 + 50
    }

    @Test
    void retakingALevelReplacesThatLevelsResultOnly() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        JsonNode first = fetchQuiz(token, c, "?level=INTERMEDIATE&count=10");
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(answersFor(first, 0, "INTERMEDIATE", null)))
                .andExpect(status().isCreated());
        JsonNode second = fetchQuiz(token, c, "?level=INTERMEDIATE&count=10");
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(answersFor(second, 5, "INTERMEDIATE", null)))
                .andExpect(jsonPath("$.percent").value(50));
        mvc.perform(get("/api/topics/" + c.getId()).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.levels[1].latestPercent").value(50))      // latest, not best
                .andExpect(jsonPath("$.latestPercent").value(15));               // 30 * 50%
    }

    @Test
    void sectionPracticeIsSavedButDoesNotChangeTheScore() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        JsonNode quiz = fetchQuiz(token, c, "?section=Pointers");
        assertThat(quiz.get("questions")).hasSize(9);
        assertThat(quiz.get("scored").asBoolean()).isFalse();

        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(answersFor(quiz, 0, null, "Pointers")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score").value(9))
                .andExpect(jsonPath("$.scored").value(false));

        mvc.perform(get("/api/me/dashboard").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.topics[0].latestPercent").doesNotExist())
                .andExpect(jsonPath("$.recentAttempts.length()").value(1))
                .andExpect(jsonPath("$.recentAttempts[0].scored").value(false));
    }

    @Test
    void sectionPlusLevelGivesThreeQuestions() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        JsonNode quiz = fetchQuiz(token, cTopic(), "?section=Loops&level=ADVANCED");
        assertThat(quiz.get("questions")).hasSize(3);
    }

    @Test
    void levelQuestionsCarryCodeWhereTheQuestionNeedsIt() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        JsonNode quiz = fetchQuiz(token, cTopic(), "?section=Pointers&level=INTERMEDIATE");
        assertThat(quiz.get("questions").get(0).get("code").asText()).contains("main");
    }

    @Test
    void badLevelAndSectionRequestsAreRejected() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        // nothing chosen on a topic that has levels
        mvc.perform(get("/api/topics/" + c.getId() + "/quiz").header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/topics/" + c.getId() + "/quiz").param("level", "EXPERT")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/topics/" + c.getId() + "/quiz").param("section", "No Such Section")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void cherryPickingOneEasyQuestionCannotCreateAScoredResult() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        JsonNode quiz = fetchQuiz(token, c, "?level=BEGINNER");
        Question q = questions.findById(quiz.get("questions").get(0).get("id").asLong()).orElseThrow();
        String one = "{\"answers\":[{\"questionId\":%d,\"selectedIndex\":%d}],\"level\":\"BEGINNER\"}"
                .formatted(q.getId(), q.getCorrectIndex());
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(one))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submittingQuestionsFromAnotherLevelIsRejected() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        JsonNode advanced = fetchQuiz(token, c, "?level=ADVANCED");
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(answersFor(advanced, 0, "BEGINNER", null)))
                .andExpect(status().isBadRequest());
        // a levelled topic needs to say which level or section it was
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(answersFor(advanced, 0, null, null)))
                .andExpect(status().isBadRequest());
    }

    // ---------- faculty question management ----------

    private String questionJson(Long topicId, String level, String section, String text, int correct, String... options) {
        String opts = String.join(",", java.util.Arrays.stream(options).map(o -> "\"" + o + "\"").toList());
        return "{\"topicId\":%d,%s\"section\":%s,\"text\":\"%s\",\"options\":[%s],\"correctIndex\":%d,\"explanation\":\"Because.\"}"
                .formatted(topicId, level == null ? "" : "\"level\":\"" + level + "\",",
                        section == null ? "null" : "\"" + section + "\"", text, opts, correct);
    }

    @Test
    void studentsCannotManageQuestions() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        Topic apt = topics.findByCode("apt").orElseThrow();
        mvc.perform(get("/api/faculty/questions").param("topicId", apt.getId().toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/faculty/questions").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", "Mine", "Q?", 0, "a", "b")))
                .andExpect(status().isForbidden());
    }

    @Test
    void facultyCanAddEditAndRemoveAQuestionAndStudentsSeeTheChanges() throws Exception {
        String faculty = loginFaculty();
        String student = registerStudent(uniqueEmail(), null);
        Topic apt = topics.findByCode("apt").orElseThrow();
        String section = "Test Section " + UUID.randomUUID().toString().substring(0, 6);

        // add
        String created = mvc.perform(post("/api/faculty/questions").header("Authorization", bearer(faculty))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", section, "What is 2+2?", 1, "3", "4", "5", "6")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.key").value(org.hamcrest.Matchers.startsWith("custom-")))
                .andExpect(jsonPath("$.correctIndex").value(1))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();

        // faculty list shows it, with the answer
        mvc.perform(get("/api/faculty/questions").param("topicId", apt.getId().toString()).param("section", section)
                        .header("Authorization", bearer(faculty)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("What is 2+2?"));

        // students get it in chapter practice, without the answer
        String practice = mvc.perform(get("/api/topics/" + apt.getId() + "/quiz").param("section", section)
                        .header("Authorization", bearer(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        assertThat(practice).doesNotContain("correctIndex");

        // edit
        mvc.perform(put("/api/faculty/questions/" + id).header("Authorization", bearer(faculty))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", section, "What is 3+3?", 0, "6", "7")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("What is 3+3?"))
                .andExpect(jsonPath("$.options.length()").value(2));

        // remove: gone for both faculty and students
        mvc.perform(delete("/api/faculty/questions/" + id).header("Authorization", bearer(faculty)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/faculty/questions").param("topicId", apt.getId().toString()).param("section", section)
                        .header("Authorization", bearer(faculty)))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/topics/" + apt.getId() + "/quiz").param("section", section)
                        .header("Authorization", bearer(student)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/faculty/questions/" + id).header("Authorization", bearer(faculty)))
                .andExpect(status().isNotFound());
        // the row is kept (so the seeder cannot bring a removed seed question back)
        assertThat(questions.findById(id)).isPresent().get().extracting(Question::isActive).isEqualTo(false);
    }

    @Test
    void invalidQuestionsAreRejected() throws Exception {
        String faculty = loginFaculty();
        Topic apt = topics.findByCode("apt").orElseThrow();
        String auth = bearer(faculty);

        // correct answer out of range
        mvc.perform(post("/api/faculty/questions").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", "S", "Q?", 5, "a", "b")))
                .andExpect(status().isBadRequest());
        // duplicate options
        mvc.perform(post("/api/faculty/questions").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", "S", "Q?", 0, "a", "a")))
                .andExpect(status().isBadRequest());
        // only one option
        mvc.perform(post("/api/faculty/questions").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", "S", "Q?", 0, "a")))
                .andExpect(status().isBadRequest());
        // levelled topic without a level
        mvc.perform(post("/api/faculty/questions").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), null, "S", "Q?", 0, "a", "b")))
                .andExpect(status().isBadRequest());
        // levelled topic without a section
        mvc.perform(post("/api/faculty/questions").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", null, "Q?", 0, "a", "b")))
                .andExpect(status().isBadRequest());
        // unknown topic
        mvc.perform(post("/api/faculty/questions").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(999999L, "BEGINNER", "S", "Q?", 0, "a", "b")))
                .andExpect(status().isNotFound());
    }

    // ---------- video lessons ----------

    private String videoJson(Long topicId, String url, String title) {
        return "{\"topicId\":%d,\"url\":\"%s\",\"title\":\"%s\",\"note\":\"Watch first\"}".formatted(topicId, url, title);
    }

    @Test
    void studentsCannotAddVideosButCanWatchThem() throws Exception {
        String student = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        mvc.perform(post("/api/faculty/videos").header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(videoJson(c.getId(), "https://youtu.be/dQw4w9WgXcQ", "x")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/topics/" + c.getId() + "/videos").header("Authorization", bearer(student)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/videos")).andExpect(status().isUnauthorized());
    }

    @Test
    void facultyAddsVideosFromAnyYouTubeLinkAndStudentsSeeThem() throws Exception {
        String faculty = loginFaculty();
        String student = registerStudent(uniqueEmail(), null);
        Topic t = topics.findByCode("apt").orElseThrow();
        String id = "abc" + UUID.randomUUID().toString().replace("-", "").substring(0, 8); // 11 chars

        // a normal watch link with extra parameters
        String res = mvc.perform(post("/api/faculty/videos").header("Authorization", bearer(faculty))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(videoJson(t.getId(), "https://www.youtube.com/watch?v=" + id + "&t=30s", "Lecture 1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("VIDEO"))
                .andExpect(jsonPath("$.embedUrl").value("https://www.youtube-nocookie.com/embed/" + id))
                .andReturn().getResponse().getContentAsString();
        long vid = json.readTree(res).get("id").asLong();

        // the same video again is refused
        mvc.perform(post("/api/faculty/videos").header("Authorization", bearer(faculty))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(videoJson(t.getId(), "https://youtu.be/" + id, "Again")))
                .andExpect(status().isConflict());

        // a playlist link
        mvc.perform(post("/api/faculty/videos").header("Authorization", bearer(faculty))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(videoJson(t.getId(), "https://www.youtube.com/playlist?list=PLxCzCOWd7aiGmiGl_DOuRMJYG8tOVuapB", "Full playlist")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("PLAYLIST"))
                .andExpect(jsonPath("$.embedUrl").value(org.hamcrest.Matchers.containsString("videoseries?list=PLxCzC")));

        mvc.perform(get("/api/topics/" + t.getId() + "/videos").header("Authorization", bearer(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.title=='Lecture 1')]").exists());

        mvc.perform(delete("/api/faculty/videos/" + vid).header("Authorization", bearer(faculty)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/faculty/videos/" + vid).header("Authorization", bearer(faculty)))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonYouTubeAndBrokenLinksAreRejected() throws Exception {
        String faculty = loginFaculty();
        Topic t = topics.findByCode("apt").orElseThrow();
        for (String bad : new String[]{"https://evil.example.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com/watch?v=short",
                "not a link", "https://youtube.com.evil.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com/"}) {
            mvc.perform(post("/api/faculty/videos").header("Authorization", bearer(faculty))
                            .contentType(MediaType.APPLICATION_JSON).content(videoJson(t.getId(), bad, "Bad")))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void starterGateSmashersPlaylistsAreSeededForCAndSql() throws Exception {
        String student = registerStudent(uniqueEmail(), null);
        for (String code : new String[]{"c", "sql"}) {
            Topic t = topics.findByCode(code).orElseThrow();
            mvc.perform(get("/api/topics/" + t.getId() + "/videos").header("Authorization", bearer(student)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].kind").value("PLAYLIST"))
                    .andExpect(jsonPath("$[0].title").value(org.hamcrest.Matchers.containsString("Gate Smashers")));
        }
    }

    // ---------- mentors, mentees and the HOD ----------

    /** The HOD creates a mentor. Returns {id, email, token, tempPassword}. */
    private JsonNode createMentor(String hod) throws Exception {
        String email = "mentor-" + UUID.randomUUID() + "@test.local";
        JsonNode created = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mentor X\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty())
                .andReturn().getResponse().getContentAsString());
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + created.get("temporaryPassword").asText() + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("FACULTY"))
                .andReturn().getResponse().getContentAsString();
        return json.createObjectNode().put("id", created.get("id").asLong()).put("email", email)
                .put("token", json.readTree(login).get("token").asText());
    }

    private void addMentee(String mentorToken, String email, String name, int expectedStatus) throws Exception {
        String body = name == null ? "{\"email\":\"" + email + "\"}"
                : "{\"email\":\"" + email + "\",\"name\":\"" + name + "\",\"batch\":\"BCA-M\"}";
        mvc.perform(post("/api/faculty/mentees").header("Authorization", bearer(mentorToken))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is(expectedStatus));
    }

    @Test
    void mentorsSeeOnlyTheirOwnMentees() throws Exception {
        String hod = loginFaculty();
        JsonNode a = createMentor(hod);
        JsonNode b = createMentor(hod);
        String email = uniqueEmail();
        registerStudent(email, null);

        addMentee(a.get("token").asText(), email, null, 201);                   // links the existing student
        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(a.get("token").asText())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.students.length()").value(1))
                .andExpect(jsonPath("$.students[0].email").value(email));
        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(b.get("token").asText())))
                .andExpect(jsonPath("$.students.length()").value(0));           // B cannot see A's mentee

        addMentee(b.get("token").asText(), email, null, 409);                   // already has a mentor
        addMentee(a.get("token").asText(), email, null, 409);                   // already mine

        // B cannot remove A's mentee; A can, and then B can take the student
        long studentId = json.readTree(mvc.perform(get("/api/faculty/cohort")
                        .header("Authorization", bearer(a.get("token").asText()))).andReturn().getResponse()
                .getContentAsString()).get("students").get(0).get("id").asLong();
        mvc.perform(delete("/api/faculty/mentees/" + studentId).header("Authorization", bearer(b.get("token").asText())))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/faculty/mentees/" + studentId).header("Authorization", bearer(a.get("token").asText())))
                .andExpect(status().isNoContent());
        addMentee(b.get("token").asText(), email, null, 201);
    }

    @Test
    void mentorCanCreateANewStudentAccountWithATemporaryPassword() throws Exception {
        JsonNode m = createMentor(loginFaculty());
        String email = uniqueEmail();
        addMentee(m.get("token").asText(), email, null, 400);                    // new student needs a name

        JsonNode res = json.readTree(mvc.perform(post("/api/faculty/mentees")
                        .header("Authorization", bearer(m.get("token").asText()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"name\":\"New Student\",\"batch\":\"BCA-M\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.created").value(true))
                .andReturn().getResponse().getContentAsString());
        String temp = res.get("temporaryPassword").asText();
        assertThat(temp).hasSize(10);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + temp + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.mentorName").value("Mentor X"));
    }

    @Test
    void staffAccountsCannotBeAddedAsMenteesAndMentorsCannotUseHodEndpoints() throws Exception {
        String hod = loginFaculty();
        JsonNode m = createMentor(hod);
        addMentee(m.get("token").asText(), "faculty@test.local", null, 400);
        mvc.perform(get("/api/hod/mentors").header("Authorization", bearer(m.get("token").asText())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(m.get("token").asText()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"x" + UUID.randomUUID() + "@test.local\"}"))
                .andExpect(status().isForbidden());
        // the same email cannot become a second mentor account
        mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dup\",\"email\":\"" + m.get("email").asText() + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void hodSeesTheDepartmentAssignsStudentsAndActsAsAMentorToo() throws Exception {
        String hod = loginFaculty();
        JsonNode m = createMentor(hod);
        String email = uniqueEmail();
        registerStudent(email, null);
        mvc.perform(get("/api/hod/cohort").param("unassigned", "true").header("Authorization", bearer(hod)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.students[*].email", hasItem(email)));
        long id = 0;
        for (JsonNode n : json.readTree(mvc.perform(get("/api/hod/cohort").param("unassigned", "true")
                .header("Authorization", bearer(hod))).andReturn().getResponse().getContentAsString()).get("students")) {
            if (n.get("email").asText().equals(email)) id = n.get("id").asLong();
        }

        mvc.perform(put("/api/hod/students/" + id + "/mentor").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":" + m.get("id").asLong() + "}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/hod/cohort").param("mentorId", m.get("id").asText()).header("Authorization", bearer(hod)))
                .andExpect(jsonPath("$.students[0].email").value(email))
                .andExpect(jsonPath("$.students[0].mentorName").value("Mentor X"));
        mvc.perform(get("/api/hod/cohort").param("unassigned", "true").header("Authorization", bearer(hod)))
                .andExpect(jsonPath("$.students[*].email", org.hamcrest.Matchers.not(hasItem(email))));
        mvc.perform(get("/api/hod/cohort").param("unassigned", "true").param("mentorId", "1")
                .header("Authorization", bearer(hod))).andExpect(status().isBadRequest());

        // the mentor table counts the mentee
        mvc.perform(get("/api/hod/mentors").header("Authorization", bearer(hod)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + m.get("id").asLong() + ")].menteeCount").value(1));

        // a student is not a valid mentor, and assigning can be undone
        mvc.perform(put("/api/hod/students/" + id + "/mentor").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":" + id + "}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/hod/students/" + id + "/mentor").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":null}"))
                .andExpect(status().isNoContent());

        // the HOD is a mentor too: own mentees only on the mentor screen
        String own = uniqueEmail();
        registerStudent(own, null);
        addMentee(hod, own, null, 201);
        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(hod)))
                .andExpect(jsonPath("$.students.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.students[*].email", hasItem(own)))
                .andExpect(jsonPath("$.students[*].email", org.hamcrest.Matchers.not(hasItem(email))));
    }

    @Test
    void usersCanChangeTheirPassword() throws Exception {
        String email = uniqueEmail();
        String token = registerStudent(email, null);
        mvc.perform(put("/api/auth/password").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"wrong-one-1\",\"newPassword\":\"Another-Pass-9\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/auth/password").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Password-123\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/auth/password").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Password-123\",\"newPassword\":\"Another-Pass-9\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password-123\",\"consent\":true}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Another-Pass-9\"}"))
                .andExpect(status().isOk());
    }

    // ---------- activity tracking ----------

    private long userId(String token) throws Exception {
        return json.readTree(mvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void timeSpentCountsOnlyShortGapsBetweenPings() throws Exception {
        String email = uniqueEmail();
        String token = registerStudent(email, null);
        long id = userId(token);
        java.time.Instant t0 = java.time.Instant.now().plusSeconds(10);

        activityService.ping(id, t0);                                    // first ping: nothing to add yet
        activityService.ping(id, t0.plusSeconds(60));                    // +60 s
        activityService.ping(id, t0.plusSeconds(120));                   // +60 s
        activityService.ping(id, t0.plusSeconds(120 + 600));             // 10 minute gap: app was closed, adds 0
        activityService.ping(id, t0.plusSeconds(120 + 600 + 60));        // +60 s
        activityService.ping(id, t0.plusSeconds(120 + 600 + 59));        // out-of-order ping: ignored, adds 0

        mvc.perform(get("/api/me/activity").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minutesSpent").value(3))          // 180 seconds
                .andExpect(jsonPath("$.loginCount").value(1))            // registering counts as the first login
                .andExpect(jsonPath("$.lastLoginAt").isNotEmpty());
    }

    @Test
    void pingEndpointNeedsLoginAndLoginsAreCounted() throws Exception {
        mvc.perform(post("/api/me/ping")).andExpect(status().isUnauthorized());
        String email = uniqueEmail();
        String token = registerStudent(email, null);
        mvc.perform(post("/api/me/ping").header("Authorization", bearer(token))).andExpect(status().isNoContent());
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + email + "\",\"password\":\"Password-123\",\"consent\":true}")).andExpect(status().isOk());
        }
        mvc.perform(get("/api/me/activity").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.loginCount").value(3));
    }

    @Test
    void mentorsAndTheHodSeeActivityOfTheirPeople() throws Exception {
        String hod = loginFaculty();
        JsonNode m = createMentor(hod);                                   // the mentor logged in once to get a token
        String email = uniqueEmail();
        String student = registerStudent(email, null);
        addMentee(m.get("token").asText(), email, null, 201);
        long sid = userId(student);
        java.time.Instant t0 = java.time.Instant.now().plusSeconds(20);
        activityService.ping(sid, t0);
        activityService.ping(sid, t0.plusSeconds(60));

        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(m.get("token").asText())))
                .andExpect(jsonPath("$.students[0].minutesSpent").value(1))
                .andExpect(jsonPath("$.students[0].loginCount").value(1))
                .andExpect(jsonPath("$.students[0].lastLoginAt").isNotEmpty())
                .andExpect(jsonPath("$.students[0].lastActiveAt").isNotEmpty());
        mvc.perform(get("/api/hod/mentors").header("Authorization", bearer(hod)))
                .andExpect(jsonPath("$[?(@.id==" + m.get("id").asLong() + ")].loginCount").value(1))
                .andExpect(jsonPath("$[?(@.id==" + m.get("id").asLong() + ")].lastLoginAt").isNotEmpty());
    }

    // ---------- v7: security, privacy, audit ----------

    private int loginStatus(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void fiveWrongPasswordsLockTheAccountAndAreAudited() throws Exception {
        String email = uniqueEmail();
        registerStudent(email, null);
        for (int i = 0; i < 5; i++) {
            assertThat(loginStatus(email, "wrong-password-" + i)).isEqualTo(401);
        }
        assertThat(loginStatus(email, "Password-123")).isEqualTo(429);       // even the right password is refused
        mvc.perform(get("/api/hod/audit").param("action", "login.locked").header("Authorization", bearer(loginFaculty())))
                .andExpect(jsonPath("$.events[*].target", hasItem(email)));
    }

    @Test
    void aSuccessfulLoginResetsTheFailureCount() throws Exception {
        String email = uniqueEmail();
        registerStudent(email, null);
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) {
                assertThat(loginStatus(email, "nope-nope-" + i)).isEqualTo(401);
            }
            assertThat(loginStatus(email, "Password-123")).isEqualTo(200);
        }
    }

    @Test
    void forgotPasswordEmailFlowWorksOnceAndHidesWhoHasAnAccount() throws Exception {
        String email = uniqueEmail();
        registerStudent(email, null);
        MailCapture.SENT.clear();
        mvc.perform(post("/api/auth/forgot").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody-" + UUID.randomUUID() + "@test.local\"}")).andExpect(status().isNoContent());
        assertThat(MailCapture.SENT).isEmpty();                                // unknown email: same answer, no mail
        mvc.perform(post("/api/auth/forgot").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}")).andExpect(status().isNoContent());
        assertThat(MailCapture.SENT).hasSize(1);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(MailCapture.SENT.get(0)[2]);
        assertThat(m.find()).isTrue();
        String token = m.group(1);

        String reset = "{\"token\":\"" + token + "\",\"newPassword\":\"Brand-New-Pass-1\"}";
        mvc.perform(post("/api/auth/reset").contentType(MediaType.APPLICATION_JSON).content(reset)).andExpect(status().isNoContent());
        assertThat(loginStatus(email, "Brand-New-Pass-1")).isEqualTo(200);
        assertThat(loginStatus(email, "Password-123")).isEqualTo(401);
        mvc.perform(post("/api/auth/reset").contentType(MediaType.APPLICATION_JSON).content(reset)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/reset").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"not-a-real-token\",\"newPassword\":\"Brand-New-Pass-1\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void mentorCreatedStudentsAcceptThePrivacyNoticeOnFirstLogin() throws Exception {
        JsonNode m = createMentor(loginFaculty());
        String email = uniqueEmail();
        String res = mvc.perform(post("/api/faculty/mentees").header("Authorization", bearer(m.get("token").asText()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"name\":\"Made By Mentor\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String temp = json.readTree(res).get("temporaryPassword").asText();
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + temp + "\"}"))
                .andExpect(jsonPath("$.user.consentNeeded").value(true)).andReturn().getResponse().getContentAsString();
        String token = json.readTree(login).get("token").asText();
        mvc.perform(post("/api/me/consent").header("Authorization", bearer(token))).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(token))).andExpect(jsonPath("$.consentNeeded").value(false));
    }

    @Test
    void studentsCanExportButNeverDeleteTheirOwnAccountOrHistory() throws Exception {
        String email = uniqueEmail();
        String token = registerStudent(email, null);
        Topic t = firstTopic();
        mvc.perform(post("/api/topics/" + t.getId() + "/attempts").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(submitBody(t.getId(), 0))).andExpect(status().isCreated());

        mvc.perform(get("/api/me/export").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.email").value(email))
                .andExpect(jsonPath("$.attempts.length()").value(1));

        // there is no self-delete any more, and students cannot reach any staff delete endpoint
        mvc.perform(delete("/api/me").header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"Password-123\"}")).andExpect(status().is4xxClientError());
        long id = userId(token);
        mvc.perform(delete("/api/hod/students/" + id).header("Authorization", bearer(token))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/faculty/mentees/" + id + "/account").header("Authorization", bearer(token))).andExpect(status().isForbidden());

        // the account and its history are still there
        assertThat(loginStatus(email, "Password-123")).isEqualTo(200);
        mvc.perform(get("/api/me/export").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.attempts.length()").value(1));
    }

    @Test
    void hodCanDeleteAStudentAndMentorsCannot() throws Exception {
        String hod = loginFaculty();
        String email = uniqueEmail();
        String tok = registerStudent(email, null);
        long id = userId(tok);
        JsonNode m = createMentor(hod);
        mvc.perform(delete("/api/hod/students/" + id).header("Authorization", bearer(m.get("token").asText())))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/hod/students/" + id).header("Authorization", bearer(hod))).andExpect(status().isNoContent());
        assertThat(loginStatus(email, "Password-123")).isEqualTo(401);
        mvc.perform(get("/api/hod/audit").param("action", "account.delete").header("Authorization", bearer(hod)))
                .andExpect(jsonPath("$.events[*].target", hasItem(email)));
    }

    @Test
    void staffCanResetPasswordsWithinTheirReach() throws Exception {
        String hod = loginFaculty();
        JsonNode a = createMentor(hod);
        JsonNode b = createMentor(hod);
        String email = uniqueEmail();
        String tok = registerStudent(email, null);
        addMentee(a.get("token").asText(), email, null, 201);
        long sid = userId(tok);

        mvc.perform(post("/api/faculty/mentees/" + sid + "/password-reset").header("Authorization", bearer(b.get("token").asText())))
                .andExpect(status().isNotFound());                              // not B's mentee
        String res = mvc.perform(post("/api/faculty/mentees/" + sid + "/password-reset")
                        .header("Authorization", bearer(a.get("token").asText())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String temp = json.readTree(res).get("temporaryPassword").asText();
        assertThat(loginStatus(email, temp)).isEqualTo(200);
        assertThat(loginStatus(email, "Password-123")).isEqualTo(401);

        mvc.perform(post("/api/hod/users/" + a.get("id").asLong() + "/password-reset").header("Authorization", bearer(hod)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.temporaryPassword").isNotEmpty());
        mvc.perform(post("/api/hod/users/" + userId(hod) + "/password-reset").header("Authorization", bearer(hod)))
                .andExpect(status().isBadRequest());                             // own password: use Account page
        mvc.perform(post("/api/hod/users/" + sid + "/password-reset").header("Authorization", bearer(a.get("token").asText())))
                .andExpect(status().isForbidden());
    }

    @Test
    void auditTrailRecordsChangesAndIsHodOnly() throws Exception {
        String hod = loginFaculty();
        Topic apt = topics.findByCode("apt").orElseThrow();
        String section = "Audit " + UUID.randomUUID().toString().substring(0, 6);
        String created = mvc.perform(post("/api/faculty/questions").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionJson(apt.getId(), "BEGINNER", section, "Audited question?", 0, "a", "b")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long qid = json.readTree(created).get("id").asLong();
        mvc.perform(delete("/api/faculty/questions/" + qid).header("Authorization", bearer(hod))).andExpect(status().isNoContent());

        mvc.perform(get("/api/hod/audit").header("Authorization", bearer(hod)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].action").value("question.remove"))
                .andExpect(jsonPath("$.events[0].actorEmail").value("faculty@test.local"))
                .andExpect(jsonPath("$.events[*].action", hasItem("question.add")));
        JsonNode m = createMentor(hod);
        mvc.perform(get("/api/hod/audit").header("Authorization", bearer(m.get("token").asText()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/hod/audit").header("Authorization", bearer(registerStudent(uniqueEmail(), null)))).andExpect(status().isForbidden());
    }

    @Test
    void anActiveSessionCanBeRefreshed() throws Exception {
        String token = registerStudent(uniqueEmail(), null);
        String res = mvc.perform(post("/api/auth/refresh").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String fresh = json.readTree(res).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(fresh))).andExpect(status().isOk());
        mvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void mentorRemindersRespectOptInOwnershipAndRateLimit() throws Exception {
        String hod = loginFaculty();
        String mentor = createMentor(hod).get("token").asText();
        String other = createMentor(hod).get("token").asText();
        String email = uniqueEmail();
        String stu = registerStudent(email, null);
        long sid = userId(stu);
        addMentee(mentor, email, null, 201);

        // bad number rejected, good one normalised (10 digits get 91 in front)
        mvc.perform(put("/api/me/contact").header("Authorization", "Bearer " + stu).contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"12ab\",\"whatsappOptIn\":true}")).andExpect(status().isBadRequest());

        // not opted in: email only
        MailCapture.SENT.clear(); MailCapture.WHATSAPP.clear();
        mvc.perform(post("/api/faculty/mentees/" + sid + "/nudge").header("Authorization", "Bearer " + mentor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.whatsapp").value("not-opted-in"));
        assertThat(MailCapture.SENT).hasSize(1);
        assertThat(MailCapture.WHATSAPP).isEmpty();

        // within 12 hours: refused
        mvc.perform(post("/api/faculty/mentees/" + sid + "/nudge").header("Authorization", "Bearer " + mentor))
                .andExpect(status().isTooManyRequests());

        // another mentor cannot remind this student
        mvc.perform(post("/api/faculty/mentees/" + sid + "/nudge").header("Authorization", "Bearer " + other))
                .andExpect(status().isNotFound());

        // the student opts in; the HOD (any student) now reaches WhatsApp... after the rate limit, so use a second student
        mvc.perform(put("/api/me/contact").header("Authorization", "Bearer " + stu).contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"98765 43210\",\"whatsappOptIn\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.phone").value("919876543210"));
        String email2 = uniqueEmail();
        String stu2 = registerStudent(email2, null);
        mvc.perform(put("/api/me/contact").header("Authorization", "Bearer " + stu2).contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"+91 91234 56789\",\"whatsappOptIn\":true}")).andExpect(status().isOk());
        mvc.perform(post("/api/hod/students/" + userId(stu2) + "/nudge").header("Authorization", "Bearer " + hod))
                .andExpect(status().isOk()).andExpect(jsonPath("$.whatsapp").value("sent"));
        assertThat(MailCapture.WHATSAPP).hasSize(1);
        assertThat(MailCapture.WHATSAPP.get(0)).startsWith("919123456789|");

        // students cannot send reminders
        mvc.perform(post("/api/faculty/mentees/" + sid + "/nudge").header("Authorization", "Bearer " + stu))
                .andExpect(status().isForbidden());
    }

    // ---------------- v8: insight ----------------

    @Test
    void questionStatisticsCountAnswersAndAreClearedWhenAQuestionIsEdited() throws Exception {
        String hod = loginFaculty();
        Topic c = cTopic();
        String stu = registerStudent(uniqueEmail(), null);
        // 15 Beginner answers, the first 5 wrong
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(stu))
                .contentType(MediaType.APPLICATION_JSON).content(submitBody(c.getId(), 5))).andExpect(status().isCreated());

        JsonNode list = json.readTree(mvc.perform(get("/api/faculty/questions?topicId=" + c.getId() + "&level=BEGINNER")
                        .header("Authorization", bearer(hod))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        int answered = 0, correct = 0;
        for (JsonNode q : list) { answered += q.get("timesAnswered").asInt(); correct += q.get("timesCorrect").asInt(); }
        assertThat(answered).isGreaterThanOrEqualTo(15);
        assertThat(correct).isGreaterThanOrEqualTo(10);
        assertThat(correct).isLessThan(answered);

        // mark one reviewed, then edit it: the mark and the statistics go away
        JsonNode q0 = null;
        for (JsonNode q : list) { if (q.get("timesAnswered").asInt() > 0) { q0 = q; break; } }
        long id = q0.get("id").asLong();
        mvc.perform(put("/api/faculty/questions/" + id + "/reviewed").header("Authorization", bearer(hod))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reviewed\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reviewedAt").isNotEmpty())
                .andExpect(jsonPath("$.reviewedBy").value("faculty@test.local"));
        String opts = json.writeValueAsString(q0.get("options"));
        mvc.perform(put("/api/faculty/questions/" + id).header("Authorization", bearer(hod))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"topicId\":%d,\"level\":\"BEGINNER\",\"section\":%s,\"text\":\"Edited text?\",\"options\":%s,\"correctIndex\":%d}"
                        .formatted(c.getId(), json.writeValueAsString(q0.get("section")), opts, q0.get("correctIndex").asInt())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.timesAnswered").value(0))
                .andExpect(jsonPath("$.reviewedAt").doesNotExist());

        // students cannot mark questions as reviewed
        mvc.perform(put("/api/faculty/questions/" + id + "/reviewed").header("Authorization", bearer(stu))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reviewed\":true}")).andExpect(status().isForbidden());
    }

    @Test
    void mentorNotesAreVisibleOnlyToTheMentorAndAdminAndFollowUpsComeDue() throws Exception {
        String hod = loginFaculty();
        String mentor = createMentor(hod).get("token").asText();
        String other = createMentor(hod).get("token").asText();
        String email = uniqueEmail();
        String stu = registerStudent(email, null);
        long sid = userId(stu);
        addMentee(mentor, email, null, 201);
        String today = java.time.LocalDate.now(com.jmit.preplacement.service.ActivityService.DAY_ZONE).toString();

        mvc.perform(post("/api/faculty/mentees/" + sid + "/notes").header("Authorization", bearer(mentor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Struggles with pointers. Call after the lab.\",\"followUpOn\":\"" + today + "\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.mine").value(true));
        // an empty note and a date in the past are refused
        mvc.perform(post("/api/faculty/mentees/" + sid + "/notes").header("Authorization", bearer(mentor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/faculty/mentees/" + sid + "/notes").header("Authorization", bearer(mentor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"x\",\"followUpOn\":\"2000-01-01\"}"))
                .andExpect(status().isBadRequest());

        // the mentor and the admin can read it; another mentor and the student cannot
        mvc.perform(get("/api/faculty/mentees/" + sid + "/detail").header("Authorization", bearer(mentor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.notes[0].text").value(org.hamcrest.Matchers.containsString("pointers")));
        mvc.perform(get("/api/hod/students/" + sid + "/detail").header("Authorization", bearer(hod)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.notes.length()").value(1))
                .andExpect(jsonPath("$.notes[0].mine").value(false));
        mvc.perform(get("/api/faculty/mentees/" + sid + "/detail").header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/faculty/mentees/" + sid + "/detail").header("Authorization", bearer(stu)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/faculty/mentees/" + sid + "/notes").header("Authorization", bearer(other))
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"hi\"}")).andExpect(status().isNotFound());

        // due today -> shows in the mentor's follow-ups; ticking it off removes it
        JsonNode due = json.readTree(mvc.perform(get("/api/faculty/followups").header("Authorization", bearer(mentor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString());
        long noteId = due.get(0).get("noteId").asLong();
        mvc.perform(put("/api/faculty/notes/" + noteId + "/done").header("Authorization", bearer(other))
                .contentType(MediaType.APPLICATION_JSON).content("{\"done\":true}")).andExpect(status().isNotFound());
        mvc.perform(put("/api/faculty/notes/" + noteId + "/done").header("Authorization", bearer(mentor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"done\":true}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/faculty/followups").header("Authorization", bearer(mentor)))
                .andExpect(jsonPath("$.length()").value(0));

        // deleting the student removes the notes too (no foreign-key error)
        mvc.perform(delete("/api/hod/students/" + sid).header("Authorization", bearer(hod))).andExpect(status().isNoContent());
    }

    @Test
    void progressShowsScoreHistoryAndDailyMinutes() throws Exception {
        Topic c = cTopic();
        String stu = registerStudent(uniqueEmail(), null);
        long id = userId(stu);
        mvc.perform(post("/api/topics/" + c.getId() + "/attempts").header("Authorization", bearer(stu))
                .contentType(MediaType.APPLICATION_JSON).content(submitBody(c.getId(), 3))).andExpect(status().isCreated());
        java.time.Instant t0 = java.time.Instant.now();
        activityService.ping(id, t0);
        activityService.ping(id, t0.plusSeconds(60));
        activityService.ping(id, t0.plusSeconds(120));

        JsonNode p = json.readTree(mvc.perform(get("/api/me/progress").header("Authorization", bearer(stu)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.attempts.length()").value(1))
                .andExpect(jsonPath("$.days.length()").value(14))
                .andReturn().getResponse().getContentAsString());
        assertThat(p.get("attempts").get(0).get("percent").asInt()).isEqualTo(80);   // 12 of 15
        int minutes = 0;
        for (JsonNode d : p.get("days")) { minutes += d.get("minutes").asInt(); }
        assertThat(minutes).isGreaterThanOrEqualTo(1);                               // 120 s, unless midnight fell in between
    }

    @Test
    void csvReportIsSafeForExcelAndRestrictedToTheMentorsOwnStudents() throws Exception {
        String hod = loginFaculty();
        String mentor = createMentor(hod).get("token").asText();
        String evil = uniqueEmail();
        makeStudent("=cmd|calc", evil, "Password-123", "BCA, Y1", null, true);
        String mine = uniqueEmail();
        registerStudent(mine, null);
        addMentee(mentor, evil, null, 201);

        String csv = mvc.perform(get("/api/faculty/cohort.csv").header("Authorization", bearer(mentor)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("my-mentees.csv")))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).contains("Name,Email,Batch,Mentor");
        assertThat(csv).contains("'=cmd|calc");          // formula neutralised
        assertThat(csv).contains("\"BCA, Y1\"");         // comma quoted
        assertThat(csv).doesNotContain(mine);             // not their mentee

        mvc.perform(get("/api/hod/cohort.csv").header("Authorization", bearer(mentor))).andExpect(status().isForbidden());
        String all = mvc.perform(get("/api/hod/cohort.csv").header("Authorization", bearer(hod)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(all).contains(mine);
        // exports are recorded
        mvc.perform(get("/api/hod/audit?action=report").header("Authorization", bearer(hod)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    @Test
    void cohortRowsCarryDaysInactive() throws Exception {
        String hod = loginFaculty();
        String mentor = createMentor(hod).get("token").asText();
        String email = uniqueEmail();
        registerStudent(email, null);
        addMentee(mentor, email, null, 201);
        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(mentor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.students[0].inactiveDays").value(0));
    }

    // ---------- v8.1: HOD, reports, handouts, export ----------

    @Test
    void hodControlsMentorsAndStudentsButNotTheAdminsPowers() throws Exception {
        String admin = loginFaculty();
        String email = "hod-" + UUID.randomUUID() + "@test.local";
        JsonNode created = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Real HOD\",\"email\":\"" + email + "\",\"viewOnly\":true}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String hod = login(email, created.get("temporaryPassword").asText());
        long hodId = created.get("id").asLong();
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(hod))).andExpect(jsonPath("$.role").value("VIEWER"));

        String student = registerStudent(uniqueEmail(), null);
        long sid = userId(student);

        // reads
        for (String path : new String[]{"/api/hod/cohort", "/api/hod/mentors", "/api/hod/pending",
                "/api/hod/students/" + sid + "/detail"}) {
            mvc.perform(get(path).header("Authorization", bearer(hod))).andExpect(status().isOk());
        }
        // the audit trail spans every department, so an HOD may not read it
        mvc.perform(get("/api/hod/audit").header("Authorization", bearer(hod))).andExpect(status().isForbidden());
        // the HOD controls mentors: creates one and resets its password
        JsonNode mentor = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(hod))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"By HOD\",\"email\":\"byhod-" + UUID.randomUUID() + "@test.local\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        mvc.perform(post("/api/hod/users/" + mentor.get("id").asLong() + "/password-reset").header("Authorization", bearer(hod)))
                .andExpect(status().isOk());
        // ... and students: assigns, adds a note, resets the password
        mvc.perform(put("/api/hod/students/" + sid + "/mentor").header("Authorization", bearer(hod)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mentorId\":" + mentor.get("id").asLong() + "}")).andExpect(status().isNoContent());
        mvc.perform(post("/api/hod/students/" + sid + "/notes").header("Authorization", bearer(hod)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"Seen by the HOD\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/hod/users/" + sid + "/password-reset").header("Authorization", bearer(hod))).andExpect(status().isOk());
        // what only the Admin may do: create an HOD, reset an HOD or the Admin
        mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(hod)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Another\",\"email\":\"another-" + UUID.randomUUID() + "@test.local\",\"viewOnly\":true}"))
                .andExpect(status().isForbidden());
        long adminId = userRepo.findByEmail("faculty@test.local").orElseThrow().getId();
        mvc.perform(post("/api/hod/users/" + adminId + "/password-reset").header("Authorization", bearer(hod))).andExpect(status().isNotFound());
        // the Admin can reset the HOD's password
        mvc.perform(post("/api/hod/users/" + hodId + "/password-reset").header("Authorization", bearer(admin))).andExpect(status().isOk());
        // students are never assigned to an HOD; HOD has no mentee list of its own
        mvc.perform(put("/api/hod/students/" + sid + "/mentor").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mentorId\":" + hodId + "}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/faculty/cohort").header("Authorization", bearer(hod))).andExpect(status().isForbidden());
        // finally the HOD may delete a student
        mvc.perform(delete("/api/hod/students/" + sid).header("Authorization", bearer(hod))).andExpect(status().isNoContent());
        // students cannot read the department pages
        mvc.perform(get("/api/hod/cohort").header("Authorization", bearer(registerStudent(uniqueEmail(), null)))).andExpect(status().isForbidden());
    }

    @Test
    void signupsWaitForApprovalAndOnlyTheRightPeopleDecide() throws Exception {
        String admin = loginFaculty();
        JsonNode a = createMentor(admin);
        JsonNode b = createMentor(admin);
        String mail1 = uniqueEmail(), mail2 = uniqueEmail();
        for (String e : new String[]{mail1, mail2}) {
            makeStudent("New", e, "Password-123", null, a.get("id").asLong(), false);   // an older signup still waiting
        }
        // a pending student cannot log in, even with the right password
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + mail1 + "\",\"password\":\"Password-123\"}"))
                .andExpect(status().isForbidden());
        // the chosen mentor sees it, another mentor does not
        mvc.perform(get("/api/faculty/pending").header("Authorization", bearer(a.get("token").asText())))
                .andExpect(content().string(containsString(mail1)));
        mvc.perform(get("/api/faculty/pending").header("Authorization", bearer(b.get("token").asText())))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(mail1))));
        long id1 = userRepo.findByEmail(mail1).orElseThrow().getId();
        long id2 = userRepo.findByEmail(mail2).orElseThrow().getId();
        mvc.perform(put("/api/faculty/mentees/" + id1 + "/approve").header("Authorization", bearer(b.get("token").asText())))
                .andExpect(status().isNotFound());
        // the Admin sees everything pending and not-yet-approved students are absent from the department list
        mvc.perform(get("/api/hod/pending").header("Authorization", bearer(admin)))
                .andExpect(content().string(containsString(mail1))).andExpect(content().string(containsString(mail2)));
        mvc.perform(get("/api/hod/cohort").header("Authorization", bearer(admin)))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(mail1))));
        // approve one (by the mentor) and reject the other (by the Admin)
        mvc.perform(put("/api/faculty/mentees/" + id1 + "/approve").header("Authorization", bearer(a.get("token").asText())))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/hod/students/" + id2 + "/signup").header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        assertThat(userRepo.existsByEmail(mail2)).isFalse();
        login(mail1, "Password-123");
        // approving or rejecting an already-approved student is refused
        mvc.perform(delete("/api/hod/students/" + id1 + "/signup").header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
        // students cannot approve anyone
        mvc.perform(put("/api/hod/students/" + id1 + "/approve").header("Authorization", bearer(login(mail1, "Password-123"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/faculty/pending").header("Authorization", bearer(login(mail1, "Password-123"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentTableCanBePagedAndSearchedWhileTotalsStayWholeGroup() throws Exception {
        String admin = loginFaculty();
        String tag = "pg" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 5; i++) {
            registerStudent(tag + "-" + i + "@test.local", null);
        }
        // not paged: everyone, as before
        JsonNode all = json.readTree(mvc.perform(get("/api/hod/cohort").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(all.get("size").asInt()).isZero();
        assertThat(all.get("students").size()).isEqualTo(all.get("total").asInt());
        // paged: two rows, the total still counts every match, the band totals still describe the whole group
        JsonNode p0 = json.readTree(mvc.perform(get("/api/hod/cohort").param("q", tag).param("size", "2").param("page", "0")
                        .header("Authorization", bearer(admin))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(p0.get("students").size()).isEqualTo(2);
        assertThat(p0.get("total").asInt()).isEqualTo(5);
        long bandSum = 0;
        for (JsonNode c : p0.get("bandCounts")) bandSum += c.asLong();
        assertThat(bandSum).isEqualTo(all.get("total").asLong());
        JsonNode p2 = json.readTree(mvc.perform(get("/api/hod/cohort").param("q", tag).param("size", "2").param("page", "2")
                        .header("Authorization", bearer(admin))).andReturn().getResponse().getContentAsString());
        assertThat(p2.get("students").size()).isEqualTo(1);               // 5 matches: 2 + 2 + 1
        JsonNode past = json.readTree(mvc.perform(get("/api/hod/cohort").param("q", tag).param("size", "2").param("page", "9")
                        .header("Authorization", bearer(admin))).andReturn().getResponse().getContentAsString());
        assertThat(past.get("students").size()).isZero();                  // beyond the end: empty, not an error
        // an oversized page is limited
        JsonNode big = json.readTree(mvc.perform(get("/api/hod/cohort").param("size", "100000")
                        .header("Authorization", bearer(admin))).andReturn().getResponse().getContentAsString());
        assertThat(big.get("size").asInt()).isEqualTo(200);
        // a mentor's own list pages too
        String mentorTok = createMentor(admin).get("token").asText();
        mvc.perform(get("/api/faculty/cohort").param("size", "10").header("Authorization", bearer(mentorTok)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void manyPingsAndLoginsAtOnceDoNotStarveTheDatabaseConnectionPool() throws Exception {
        // Regression test for a deadlock found by the load test: a ping held one connection while asking for a second.
        int n = 60;
        java.util.List<String> emails = new ArrayList<>();
        java.util.List<Long> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String e = uniqueEmail();
            registerStudent(e, null);
            emails.add(e);
            ids.add(userRepo.findByEmail(e).orElseThrow().getId());
        }
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(n);
        // phase 1: all pings at once, each exactly 60 s after that student's last activity
        java.util.List<java.util.concurrent.Future<?>> pings = new ArrayList<>();
        for (long id : ids) {
            java.time.Instant at = userRepo.findById(id).orElseThrow().getLastActiveAt().plusSeconds(60);
            pings.add(pool.submit(() -> activityService.ping(id, at)));
        }
        for (var f : pings) f.get(60, java.util.concurrent.TimeUnit.SECONDS);
        for (long id : ids) assertThat(userRepo.findById(id).orElseThrow().getActiveSeconds()).isEqualTo(60);
        // phase 2: all logins at once
        java.util.List<java.util.concurrent.Future<Integer>> logins = new ArrayList<>();
        for (String e : emails) {
            logins.add(pool.submit(() -> mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + e + "\",\"password\":\"Password-123\"}"))
                    .andReturn().getResponse().getStatus()));
        }
        for (var f : logins) assertThat(f.get(60, java.util.concurrent.TimeUnit.SECONDS)).isEqualTo(200);
        pool.shutdown();
    }

    // ---------- v9.1: edit and delete accounts ----------

    @Test
    void adminAndHodCanEditAndDeleteMentorsAndStudentsMentorsOnlyTheirOwn() throws Exception {
        String admin = loginFaculty();
        String hod = createHodToken(admin);
        JsonNode m1 = createMentor(admin);
        JsonNode m2 = createMentor(admin);
        String t1 = m1.get("token").asText();
        // a student of mentor 1 and a student of mentor 2
        String mine = uniqueEmail(), other = uniqueEmail();
        registerStudent(mine, "B1"); registerStudent(other, "B1");
        long mineId = userRepo.findByEmail(mine).orElseThrow().getId();
        long otherId = userRepo.findByEmail(other).orElseThrow().getId();
        mvc.perform(put("/api/hod/students/" + mineId + "/mentor").header("Authorization", bearer(hod))
                .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":" + m1.get("id").asLong() + "}")).andExpect(status().isNoContent());
        mvc.perform(put("/api/hod/students/" + otherId + "/mentor").header("Authorization", bearer(hod))
                .contentType(MediaType.APPLICATION_JSON).content("{\"mentorId\":" + m2.get("id").asLong() + "}")).andExpect(status().isNoContent());

        // a mentor edits their own mentee (new name, email, batch) but not someone else's
        String newMail = uniqueEmail();
        mvc.perform(put("/api/faculty/mentees/" + mineId).header("Authorization", bearer(t1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\",\"email\":\"" + newMail.toUpperCase() + "\",\"batch\":\"B2\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(newMail)).andExpect(jsonPath("$.batch").value("B2"));
        mvc.perform(put("/api/faculty/mentees/" + otherId).header("Authorization", bearer(t1)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"X\",\"email\":\"x@test.local\"}")).andExpect(status().isNotFound());
        // an email already in use is refused
        mvc.perform(put("/api/faculty/mentees/" + mineId).header("Authorization", bearer(t1)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Renamed\",\"email\":\"" + other + "\"}")).andExpect(status().isConflict());
        // the renamed student can log in with the new email
        login(newMail, "Password-123");
        // a mentor cannot delete someone else's mentee, but can delete their own
        mvc.perform(delete("/api/faculty/mentees/" + otherId + "/account").header("Authorization", bearer(t1))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/faculty/mentees/" + mineId + "/account").header("Authorization", bearer(t1))).andExpect(status().isNoContent());
        assertThat(userRepo.findById(mineId)).isEmpty();

        // the HOD edits a mentor, then deletes mentor 2: their student stays, unassigned
        mvc.perform(put("/api/hod/users/" + m2.get("id").asLong()).header("Authorization", bearer(hod)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New Name\",\"email\":\"" + m2.get("email").asText() + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("New Name"));
        mvc.perform(delete("/api/hod/mentors/" + m2.get("id").asLong()).header("Authorization", bearer(hod))).andExpect(status().isNoContent());
        assertThat(userRepo.findById(m2.get("id").asLong())).isEmpty();
        assertThat(userRepo.findById(otherId).orElseThrow().getMentor()).isNull();
        // a mentor cannot use the department endpoints
        mvc.perform(delete("/api/hod/mentors/" + m1.get("id").asLong()).header("Authorization", bearer(t1))).andExpect(status().isForbidden());
    }

    @Test
    void onlyAdminManagesHodsAndNobodyDeletesTheAdminOrThemselves() throws Exception {
        String admin = loginFaculty();
        String hod = createHodToken(admin);
        JsonNode hod2 = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Other HOD\",\"email\":\"oh-" + UUID.randomUUID() + "@test.local\",\"viewOnly\":true}"))
                .andReturn().getResponse().getContentAsString());
        long hodId = hod2.get("id").asLong();
        long adminId = userRepo.findByEmail("faculty@test.local").orElseThrow().getId();
        // an HOD cannot edit or delete another HOD, nor the Admin
        mvc.perform(delete("/api/hod/mentors/" + hodId).header("Authorization", bearer(hod))).andExpect(status().isForbidden());
        // the Admin works at college level, outside every department, so an HOD cannot even see that account
        mvc.perform(delete("/api/hod/mentors/" + adminId).header("Authorization", bearer(hod))).andExpect(status().isNotFound());
        mvc.perform(put("/api/hod/users/" + adminId).header("Authorization", bearer(hod)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Hacked\",\"email\":\"hack@test.local\"}")).andExpect(status().isNotFound());
        // the Admin cannot delete themselves
        mvc.perform(delete("/api/hod/mentors/" + adminId).header("Authorization", bearer(admin))).andExpect(status().isBadRequest());
        // the Admin can delete an HOD
        JsonNode other = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"H2\",\"email\":\"h2-" + UUID.randomUUID() + "@test.local\",\"viewOnly\":true}"))
                .andReturn().getResponse().getContentAsString());
        mvc.perform(delete("/api/hod/mentors/" + other.get("id").asLong()).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
    }

    @Test
    void deletingAMentorKeepsTheNoticesTheyPosted() throws Exception {
        String admin = loginFaculty();
        String hodEmail = "hod-" + UUID.randomUUID() + "@test.local";
        JsonNode c = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Poster\",\"email\":\"" + hodEmail + "\",\"viewOnly\":true}"))
                .andReturn().getResponse().getContentAsString());
        String hod = login(hodEmail, c.get("temporaryPassword").asText());
        long notice = postNotice(hod, "");
        mvc.perform(delete("/api/hod/mentors/" + c.get("id").asLong()).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        assertThat(boardHas(admin, notice)).isTrue();
    }

    // ---------- v9: placement notice board ----------

    private static final String NOTICE_BASE = "\"title\":\"Campus drive\",\"company\":\"Acme Tech\",\"details\":\"Walk-in on campus.\"";

    private String createHodToken(String admin) throws Exception {
        String email = "hod-" + UUID.randomUUID() + "@test.local";
        JsonNode c = json.readTree(mvc.perform(post("/api/hod/mentors").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Board HOD\",\"email\":\"" + email + "\",\"viewOnly\":true}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        return login(email, c.get("temporaryPassword").asText());
    }

    private long postNotice(String token, String extraJson) throws Exception {
        return json.readTree(mvc.perform(post("/api/notices").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{" + NOTICE_BASE + extraJson + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .get("notice").get("id").asLong();
    }

    private boolean boardHas(String token, long id) throws Exception {
        JsonNode b = json.readTree(mvc.perform(get("/api/notices").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        for (JsonNode n : b.get("notices")) if (n.get("id").asLong() == id) return true;
        return false;
    }

    @Test
    void onlyAdminAndHodCanPostNoticesAndEveryoneCanRead() throws Exception {
        String admin = loginFaculty();
        String hod = createHodToken(admin);
        String mentor = createMentor(admin).get("token").asText();
        String student = registerStudent(uniqueEmail(), null);
        String body = "{" + NOTICE_BASE + "}";
        for (String t : new String[]{student, mentor}) {
            mvc.perform(post("/api/notices").header("Authorization", bearer(t)).contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/notices").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        long byAdmin = postNotice(admin, "");
        long byHod = postNotice(hod, ",\"pinned\":true");
        for (String t : new String[]{student, mentor, hod, admin}) {
            assertThat(boardHas(t, byAdmin)).isTrue();
            assertThat(boardHas(t, byHod)).isTrue();
        }
        // students and mentors cannot edit, close or delete either
        for (String t : new String[]{student, mentor}) {
            mvc.perform(put("/api/notices/" + byAdmin + "/closed").header("Authorization", bearer(t))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"closed\":true}")).andExpect(status().isForbidden());
            mvc.perform(delete("/api/notices/" + byAdmin).header("Authorization", bearer(t))).andExpect(status().isForbidden());
        }
    }

    @Test
    void noticeInputIsValidatedAndUnsafeLinksAreRefused() throws Exception {
        String admin = loginFaculty();
        for (String bad : new String[]{
                "{\"company\":\"A\",\"details\":\"d\"}",                                              // no title
                "{\"title\":\"T\",\"details\":\"d\"}",                                                // no company
                "{\"title\":\"T\",\"company\":\"A\"}",                                                // no details
                "{" + NOTICE_BASE + ",\"applyLink\":\"javascript:alert(1)\"}",                          // script link
                "{" + NOTICE_BASE + ",\"applyLink\":\"ftp://example.com/x\"}"}) {
            mvc.perform(post("/api/notices").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                    .content(bad)).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/notices").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content("{" + NOTICE_BASE + ",\"applyLink\":\"https://example.com/apply\"}")).andExpect(status().isCreated());
    }

    @Test
    void batchTargetedNoticesReachOnlyThatBatchAndAllStaff() throws Exception {
        String admin = loginFaculty();
        String tag = "BT" + UUID.randomUUID().toString().substring(0, 6);
        String mine = registerStudent(uniqueEmail(), tag.toLowerCase());     // matched ignoring case
        String other = registerStudent(uniqueEmail(), "OTHER-" + tag);
        String mentor = createMentor(admin).get("token").asText();
        long targeted = postNotice(admin, ",\"targetBatch\":\"" + tag + "\"");
        long everyone = postNotice(admin, "");
        assertThat(boardHas(mine, targeted)).isTrue();
        assertThat(boardHas(other, targeted)).isFalse();
        assertThat(boardHas(other, everyone)).isTrue();
        assertThat(boardHas(mentor, targeted)).isTrue();
    }

    @Test
    void newBadgeCountsUnseenOpenNoticesAndClearsWhenTheBoardIsOpened() throws Exception {
        String admin = loginFaculty();
        String student = registerStudent(uniqueEmail(), "NEWTEST");
        mvc.perform(post("/api/notices/seen").header("Authorization", bearer(student))).andExpect(status().isNoContent());
        mvc.perform(get("/api/notices/count").header("Authorization", bearer(student))).andExpect(jsonPath("$.newCount").value(0));
        Thread.sleep(20);                                                    // createdAt must be after "seen"
        long id = postNotice(admin, ",\"targetBatch\":\"NEWTEST\"");
        mvc.perform(get("/api/notices/count").header("Authorization", bearer(student))).andExpect(jsonPath("$.newCount").value(1));
        // a closed notice is not "new"
        mvc.perform(put("/api/notices/" + id + "/closed").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"closed\":true}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/notices/count").header("Authorization", bearer(student))).andExpect(jsonPath("$.newCount").value(0));
        mvc.perform(put("/api/notices/" + id + "/closed").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"closed\":false}")).andExpect(status().isNoContent());
        mvc.perform(post("/api/notices/seen").header("Authorization", bearer(student))).andExpect(status().isNoContent());
        mvc.perform(get("/api/notices/count").header("Authorization", bearer(student))).andExpect(jsonPath("$.newCount").value(0));
    }

    @Test
    void emailOptionSendsOnlyToEligibleApprovedStudentsAndEditAndDeleteWork() throws Exception {
        String admin = loginFaculty();
        String tag = "EM" + UUID.randomUUID().toString().substring(0, 6);
        String e1 = uniqueEmail(), e2 = uniqueEmail(), e3 = uniqueEmail(), pendingMail = uniqueEmail();
        registerStudent(e1, tag);
        registerStudent(e2, tag);
        registerStudent(e3, "NOT-" + tag);
        // a pending (not yet approved) student of the right batch gets nothing
        makeStudent("Pending", pendingMail, "Password-123", tag, signupMentor, false);
        MailCapture.SENT.clear();
        JsonNode created = json.readTree(mvc.perform(post("/api/notices").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + NOTICE_BASE + ",\"targetBatch\":\"" + tag + "\",\"emailStudents\":true}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(created.get("emailed").asInt()).isEqualTo(2);
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline
                && MailCapture.SENT.stream().filter(m -> m[1].contains("Acme Tech")).count() < 2) {
            Thread.sleep(50);
        }
        List<String> to = MailCapture.SENT.stream().filter(m -> m[1].contains("Acme Tech")).map(m -> m[0]).toList();
        assertThat(to).containsExactlyInAnyOrder(e1.toLowerCase(), e2.toLowerCase());
        assertThat(MailCapture.SENT.stream().filter(m -> m[1].contains("Acme Tech")).findFirst().orElseThrow()[2]).contains("/#/notices");
        // without the tick nobody is emailed
        MailCapture.SENT.clear();
        assertThat(json.readTree(mvc.perform(post("/api/notices").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{" + NOTICE_BASE + ",\"targetBatch\":\"" + tag + "\"}"))
                .andReturn().getResponse().getContentAsString()).get("emailed").asInt()).isZero();
        // edit and delete
        long id = created.get("notice").get("id").asLong();
        mvc.perform(put("/api/notices/" + id).header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated\",\"company\":\"Acme Tech\",\"details\":\"New details\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated"));
        mvc.perform(delete("/api/notices/" + id).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        assertThat(boardHas(admin, id)).isFalse();
        mvc.perform(delete("/api/notices/" + id).header("Authorization", bearer(admin))).andExpect(status().isNotFound());
    }

    @Test
    void studentReportsCountOncePerStudentAndClearWhenQuestionIsEdited() throws Exception {
        String hod = loginFaculty();
        String a = registerStudent(uniqueEmail(), null);
        String b = registerStudent(uniqueEmail(), null);
        Topic c = cTopic();
        long qid = fetchQuiz(a, c, "?level=BEGINNER").get("questions").get(0).get("id").asLong();

        mvc.perform(post("/api/questions/" + qid + "/report").header("Authorization", bearer(a))).andExpect(status().isNoContent());
        mvc.perform(post("/api/questions/" + qid + "/report").header("Authorization", bearer(a))).andExpect(status().isNoContent());
        mvc.perform(post("/api/questions/" + qid + "/report").header("Authorization", bearer(b))).andExpect(status().isNoContent());
        mvc.perform(post("/api/questions/99999999/report").header("Authorization", bearer(a))).andExpect(status().isNotFound());
        mvc.perform(post("/api/questions/" + qid + "/report")).andExpect(status().isUnauthorized());

        JsonNode node = null;
        for (JsonNode q : json.readTree(mvc.perform(get("/api/faculty/questions?topicId=" + c.getId()).header("Authorization", bearer(hod)))
                .andReturn().getResponse().getContentAsString())) {
            if (q.get("id").asLong() == qid) node = q;
        }
        assertThat(node).isNotNull();
        assertThat(node.get("reports").asInt()).isEqualTo(2);   // two students, one of them clicked twice

        mvc.perform(put("/api/faculty/questions/" + qid).header("Authorization", bearer(hod)).contentType(MediaType.APPLICATION_JSON)
                .content(node.toString())).andExpect(status().isOk()).andExpect(jsonPath("$.reports").value(0));
    }

    @Test
    void handoutsAreSeededAndOnlyStaffCanEditThem() throws Exception {
        String student = registerStudent(uniqueEmail(), null);
        String mentor = createMentor(loginFaculty()).get("token").asText();
        long id = cTopic().getId();
        mvc.perform(get("/api/topics/" + id).header("Authorization", bearer(student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.handout").value(containsString("## ")));
        mvc.perform(put("/api/faculty/questions/topics/" + id + "/handout").header("Authorization", bearer(student))
                .contentType(MediaType.APPLICATION_JSON).content("{\"handout\":\"hacked\"}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/faculty/questions/topics/" + id + "/handout").header("Authorization", bearer(mentor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"handout\":\"## New\\n- point\"}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/topics/" + id).header("Authorization", bearer(student)))
                .andExpect(jsonPath("$.handout").value("## New\n- point"));
    }

    @Test
    void dataExportIncludesMentorNotes() throws Exception {
        String hod = loginFaculty();
        String mentor = createMentor(hod).get("token").asText();
        String email = uniqueEmail();
        String student = registerStudent(email, null);
        long sid = userId(student);
        addMentee(mentor, email, null, 201);
        mvc.perform(post("/api/faculty/mentees/" + sid + "/notes").header("Authorization", bearer(mentor))
                .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Needs help with pointers\"}")).andExpect(status().isCreated());
        mvc.perform(get("/api/me/export").header("Authorization", bearer(student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mentorNotes[0].text").value("Needs help with pointers"));
    }
}
