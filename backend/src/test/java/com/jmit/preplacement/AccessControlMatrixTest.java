package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * URL-level access-control matrix: every REST endpoint x every kind of caller.
 *
 * <p>What it proves. For each of the application's /api endpoints (the list is read from Spring's own handler
 * registry, so a new endpoint fails this test until it is added to the matrix) and for each caller (no token,
 * student, mentor, department head, administrator) it sends one request and checks the status against an
 * independent statement of the intended rule:
 * <ul>
 *   <li>no token on a protected endpoint: 401;</li>
 *   <li>a logged-in caller whose role the URL rule excludes: 403;</li>
 *   <li>a caller the URL rule admits: neither 401 nor 403 (the endpoint may still answer 400 or 404 because the
 *       probe sends an empty body and an id that does not exist; that is deliberate, it keeps the probe free of
 *       side effects);</li>
 *   <li>three endpoints that the service layer reserves for the administrator also refuse the department head.</li>
 * </ul>
 * The observed statuses are written to target/access-control-matrix.csv so the table in the paper or a report is
 * generated from a run, not typed by hand.
 *
 * <p>What it does not prove. Rules that depend on a valid request body or on who owns a record (for example "a
 * mentor can only touch their own mentees") are tested with real data in {@link SecurityNegativeTest}.
 * In the code the administrator is Role.HOD and the department head is Role.VIEWER.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:acmatrix;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AccessControlMatrixTest {

    enum Caller { ANON, STUDENT, MENTOR, DEPT_HEAD, ADMIN }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RequestMappingHandlerMapping handlerMapping;

    private static final String MISSING_ID = "999999999";
    private static final AntPathMatcher ANT = new AntPathMatcher();

    /** Endpoints that the service layer (not the URL rule) restricts to the administrator, observable with an empty body. */
    private static final Set<String> ADMIN_ONLY_IN_SERVICE = Set.of(
            "DELETE /api/hod/departments/{id}", "PUT /api/hod/users/{id}/department", "GET /api/hod/audit");

    private final String[] token = new String[Caller.values().length];

    @BeforeAll
    void createOneUserOfEachKind() throws Exception {
        String admin = login("faculty@test.local", "Faculty-Test-123");
        long bca = json.readTree(mvc.perform(get("/api/hod/departments").header("Authorization", "Bearer " + admin))
                .andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
        JsonNode head = postJson("/api/hod/mentors", admin,
                "{\"name\":\"Head\",\"email\":\"head@matrix.local\",\"viewOnly\":true,\"departmentId\":" + bca + "}");
        String headToken = login("head@matrix.local", head.get("temporaryPassword").asText());
        JsonNode mentor = postJson("/api/hod/mentors", headToken, "{\"name\":\"Mentor\",\"email\":\"mentor@matrix.local\"}");
        String mentorToken = login("mentor@matrix.local", mentor.get("temporaryPassword").asText());
        JsonNode student = postJson("/api/faculty/mentees", mentorToken,
                "{\"name\":\"Student\",\"email\":\"student@matrix.local\",\"batch\":\"B1\"}");
        String studentToken = login("student@matrix.local", student.get("temporaryPassword").asText());
        token[Caller.ANON.ordinal()] = null;
        token[Caller.STUDENT.ordinal()] = studentToken;
        token[Caller.MENTOR.ordinal()] = mentorToken;
        token[Caller.DEPT_HEAD.ordinal()] = headToken;
        token[Caller.ADMIN.ordinal()] = admin;
    }

    private String login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    private JsonNode postJson(String path, String tok, String body) throws Exception {
        return json.readTree(mvc.perform(post(path)
                .header("Authorization", "Bearer " + tok).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString());
    }

    /** Every /api endpoint the application registers, as "METHOD /api/path/{id}" with path variables normalised. */
    private Set<String> registeredEndpoints() {
        Set<String> out = new TreeSet<>();
        for (RequestMappingInfo info : handlerMapping.getHandlerMethods().keySet()) {
            var patterns = info.getPathPatternsCondition().getPatternValues();
            var methods = info.getMethodsCondition().getMethods();
            for (String p : patterns) {
                if (!p.startsWith("/api")) continue;
                for (var m : methods) out.add(m.name() + " " + p.replaceAll("\\{[^/}]+}", "{id}"));
            }
        }
        return out;
    }

    /** The intended URL rule, written out independently of SecurityConfig (first matching rule wins, as there). */
    static boolean urlRuleAdmits(String method, String path, Caller who) {
        boolean loggedIn = who != Caller.ANON;
        if (ANT.match("/api/health", path) || ANT.match("/api/auth/login", path)
                || ANT.match("/api/auth/forgot", path) || ANT.match("/api/auth/reset", path)) return true;
        if (ANT.match("/api/hod/**", path)) return who == Caller.DEPT_HEAD || who == Caller.ADMIN;
        boolean noticeWrite = (method.equals("POST") && ANT.match("/api/notices", path))
                || (method.equals("PUT") && (ANT.match("/api/notices/*", path) || ANT.match("/api/notices/*/closed", path)))
                || (method.equals("DELETE") && ANT.match("/api/notices/*", path));
        if (noticeWrite) return who == Caller.DEPT_HEAD || who == Caller.ADMIN;
        if (ANT.match("/api/faculty/coding/**", path)) return who == Caller.MENTOR || who == Caller.DEPT_HEAD || who == Caller.ADMIN;
        if (ANT.match("/api/faculty/**", path)) return who == Caller.MENTOR || who == Caller.ADMIN;
        return loggedIn;
    }

    private static boolean isPublic(String path) {
        return path.equals("/api/health") || path.equals("/api/auth/login")
                || path.equals("/api/auth/forgot") || path.equals("/api/auth/reset");
    }

    private int status(String method, String path, String tok) throws Exception {
        MockHttpServletRequestBuilder b = switch (method) {
            case "GET" -> get(path);
            case "POST" -> post(path);
            case "PUT" -> put(path);
            case "DELETE" -> delete(path);
            default -> throw new IllegalArgumentException(method);
        };
        if (tok != null) b.header("Authorization", "Bearer " + tok);
        if (method.equals("POST") || method.equals("PUT")) b.contentType(MediaType.APPLICATION_JSON).content("{}");
        return mvc.perform(b).andReturn().getResponse().getStatus();
    }

    @Test
    void everyEndpointFollowsTheAccessRuleForEveryKindOfCaller() throws Exception {
        Set<String> endpoints = registeredEndpoints();
        // Completeness guard: the paper reports 92 endpoints; if this number changes, the matrix and the paper must be revisited.
        assertThat(endpoints).as("registered /api endpoints").hasSize(92);

        List<String> problems = new ArrayList<>();
        StringBuilder csv = new StringBuilder("endpoint,rule_admits,ANON,STUDENT,MENTOR,DEPT_HEAD,ADMIN\n");
        for (String endpoint : endpoints) {
            String method = endpoint.substring(0, endpoint.indexOf(' '));
            String pattern = endpoint.substring(endpoint.indexOf(' ') + 1);
            String path = pattern.replace("{id}", MISSING_ID);
            StringBuilder row = new StringBuilder(endpoint).append(',');
            StringBuilder admits = new StringBuilder();
            StringBuilder observed = new StringBuilder();
            for (Caller who : Caller.values()) {
                boolean allowed = urlRuleAdmits(method, path, who);
                admits.append(allowed ? who.name().charAt(0) : '-');
                int st = status(method, path, token[who.ordinal()]);
                observed.append(',').append(st);
                String where = endpoint + " as " + who + " -> " + st;
                if (who == Caller.ANON && !isPublic(pattern)) {
                    if (st != 401) problems.add(where + " (expected 401)");
                } else if (!allowed) {
                    if (st != 403) problems.add(where + " (expected 403)");
                } else if (who == Caller.DEPT_HEAD && ADMIN_ONLY_IN_SERVICE.contains(endpoint)) {
                    if (st != 403) problems.add(where + " (expected 403 from the service layer)");
                } else if (st == 401 && !isPublic(pattern) || st == 403) {
                    problems.add(where + " (admitted by the rule, but refused)");
                }
            }
            csv.append(row).append(admits).append(observed).append('\n');
        }
        Path out = Path.of("target", "access-control-matrix.csv");
        Files.createDirectories(out.getParent());
        Files.writeString(out, csv.toString());
        assertThat(problems).as("deviations from the intended access rule").isEmpty();
    }
}
