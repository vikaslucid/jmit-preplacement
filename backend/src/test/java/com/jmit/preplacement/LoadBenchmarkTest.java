package com.jmit.preplacement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Repeatable load benchmark over real HTTP (embedded Tomcat on a random port), not MockMvc.
 *
 * <p>It is skipped in a normal {@code mvn test}. Run it with
 * <pre>mvn test -Dtest=LoadBenchmarkTest -Dbenchmark=true [-Dbenchmark.students=200] [-Dbenchmark.runs=5]
 *     [-Dbenchmark.requests=600] [-Dbenchmark.threads=1,10,50]</pre>
 *
 * <p>Method. Seed N students (each with 72 scored attempts so progress pages are non-trivial), then for each
 * concurrency level run R independent runs of a fixed workload mix after a warm-up. Every request is timed with
 * System.nanoTime around the full HTTP round trip. Per run we compute throughput and p50/p95/p99; we report the
 * median of the per-run values (and the min/max) so one noisy run does not decide the headline. Errors are any
 * non-2xx response or exception. The environment (CPU, memory, OS, JVM, database) is recorded in the output file.
 *
 * <p>Workload mix (per request, drawn at random with a fixed seed): 35% dashboard, 20% topic list, 10% topic page,
 * 15% quiz fetch followed by an attempt submission (a write), 10% mentor cohort view, 5% admin department view,
 * 5% login (password hashing). The numbers describe this machine and this database only; the default database
 * here is in-memory H2, so they say nothing about MySQL.
 *
 * <p>MySQL. To benchmark MySQL instead of H2, pass -Dbenchmark.db.url=jdbc:mysql://HOST:3306/preplacement_bench
 * -Dbenchmark.db.user=USER -Dbenchmark.db.password=PASSWORD (optionally -Dbenchmark.note="text"). The test profile
 * recreates the schema ({@code ddl-auto=create-drop}), so the database must be a throw-away one whose name contains
 * "bench"; anything else is refused before Spring starts. Steps: docs/MYSQL_BENCHMARK.md.
 *
 * <p>Cache. The department-view cache is off in the test profile (0 s) and 10 s in production. Pass -Dbenchmark.cache=10
 * to benchmark the production setting; the value is recorded in the output.
 *
 * <p>Output: target/benchmark-results.json and target/benchmark-results.md.
 */
@EnabledIfSystemProperty(named = "benchmark", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.url=${benchmark.db.url:jdbc:h2:mem:loadbench;DB_CLOSE_DELAY=-1}",
                "spring.datasource.username=${benchmark.db.user:sa}",
                "spring.datasource.password=${benchmark.db.password:}",
                "app.cohort.cache-seconds=${benchmark.cache:0}"})
@ActiveProfiles("test")
class LoadBenchmarkTest {

    // Runs when the class is loaded, before Spring starts and before it can create or drop any table.
    static {
        String externalDb = System.getProperty("benchmark.db.url");
        if (externalDb != null && !externalDb.toLowerCase(Locale.ROOT).contains("bench")) {
            throw new IllegalStateException("Refusing to run: the test profile recreates the schema (create-drop), "
                    + "which would erase real tables. Use a throw-away database whose name contains 'bench'.");
        }
    }

    @LocalServerPort int port;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtService jwt;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;

    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10)).build();

    private record Sample(String kind, long nanos, boolean ok, int status) { }

    @Test
    void run() throws Exception {
        int students = Integer.getInteger("benchmark.students", 200);
        int runs = Integer.getInteger("benchmark.runs", 5);
        int requestsPerRun = Integer.getInteger("benchmark.requests", 600);
        int[] levels = Arrays.stream(System.getProperty("benchmark.threads", "1,10,50").split(",")).mapToInt(Integer::parseInt).toArray();

        List<User> pool = seed(students);
        User admin = users.findByRole(Role.FACULTY).get(0);
        String adminToken = jwt.generate(admin);
        String studentPw = "Bench-Pass-123";
        String loginHash = encoder.encode(studentPw);
        User loginUser = pool.get(0);
        jdbc.update("update users set password_hash = ? where id = ?", loginHash, loginUser.getId());
        List<String> studentTokens = new ArrayList<>();
        for (User u : pool.subList(0, Math.min(pool.size(), 100))) studentTokens.add(jwt.generate(u));
        // a topic this student can actually open (topics are scoped by department), taken from the API itself
        long topicId = json.readTree(send("GET", "/api/topics", studentTokens.get(0), null).body()).get(0).get("id").asLong();

        // warm-up: JIT, connection pool, caches
        runOnce(60, 4, 1L, studentTokens, adminToken, topicId, loginUser.getEmail(), studentPw);

        StringBuilder md = new StringBuilder();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("environment", environment(students, runs, requestsPerRun));
        List<Map<String, Object>> levelResults = new ArrayList<>();
        md.append("# Load benchmark\n\n").append(envMarkdown((Map<String, Object>) out.get("environment"))).append('\n');
        md.append("| threads | throughput req/s (median, min-max) | p50 ms | p95 ms | p99 ms | error rate |\n|---|---|---|---|---|---|\n");
        for (int threads : levels) {
            List<double[]> perRun = new ArrayList<>(); // thr, p50, p95, p99, errors
            Map<String, List<Long>> byKind = new TreeMap<>();
            Map<String, Integer> statuses = new TreeMap<>();
            for (int r = 0; r < runs; r++) {
                List<Sample> samples = new ArrayList<>();
                long wall = runOnce(requestsPerRun, threads, 1000L + r, studentTokens, adminToken, topicId,
                        loginUser.getEmail(), studentPw, samples);
                List<Long> all = new ArrayList<>();
                int errors = 0;
                for (Sample s : samples) {
                    all.add(s.nanos());
                    if (!s.ok()) { errors++; statuses.merge(s.kind() + " -> " + s.status(), 1, Integer::sum); }
                    byKind.computeIfAbsent(s.kind(), k -> new ArrayList<>()).add(s.nanos());
                }
                Collections.sort(all);
                perRun.add(new double[]{samples.size() / (wall / 1e9), ms(pct(all, 50)), ms(pct(all, 95)),
                        ms(pct(all, 99)), samples.isEmpty() ? 0 : errors / (double) samples.size()});
            }
            Map<String, Object> lr = new LinkedHashMap<>();
            lr.put("threads", threads);
            lr.put("throughputReqPerSec", stats(perRun, 0));
            lr.put("p50Ms", stats(perRun, 1));
            lr.put("p95Ms", stats(perRun, 2));
            lr.put("p99Ms", stats(perRun, 3));
            lr.put("errorRate", stats(perRun, 4));
            lr.put("errorsByKindAndStatus", statuses);
            System.out.println("ERRORS threads=" + threads + " " + statuses);
            Map<String, Object> kinds = new LinkedHashMap<>();
            byKind.forEach((k, v) -> { Collections.sort(v); kinds.put(k, Map.of("count", v.size(),
                    "p50Ms", round(ms(pct(v, 50))), "p95Ms", round(ms(pct(v, 95))), "p99Ms", round(ms(pct(v, 99))))); });
            lr.put("byRequestKind", kinds);
            levelResults.add(lr);
            md.append(String.format(Locale.ROOT, "| %d | %.0f (%.0f-%.0f) | %.1f | %.1f | %.1f | %.2f%% |\n", threads,
                    med(perRun, 0), min(perRun, 0), max(perRun, 0), med(perRun, 1), med(perRun, 2), med(perRun, 3), med(perRun, 4) * 100));
        }
        md.append("\nPer-request-kind latency for every level is in benchmark-results.json (byRequestKind).\n");
        out.put("levels", levelResults);
        Path dir = Path.of("target");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("benchmark-results.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(out));
        Files.writeString(dir.resolve("benchmark-results.md"), md.toString());
        System.out.println(md);
    }

    // ---------- seeding ----------

    private List<User> seed(int n) {
        User mentor = users.findByRole(Role.FACULTY).get(0);
        List<User> batch = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            User u = new User();
            u.setName("Bench " + i);
            u.setEmail("bench" + i + "@test.local");
            u.setPasswordHash("x");
            u.setRole(Role.STUDENT);
            u.setBatch("BCA-2026");
            u.setApproved(true);
            u.setMentor(i < 40 ? mentor : null);
            batch.add(u);
        }
        users.saveAll(batch);
        List<Long> topicIds = jdbc.queryForList("select id from topics", Long.class);
        String[] levels = {"BEGINNER", "INTERMEDIATE", "ADVANCED"};
        List<Object[]> rows = new ArrayList<>();
        Timestamp now = Timestamp.from(Instant.now());
        for (User u : batch) for (Long t : topicIds) for (String level : levels) for (int round = 0; round < 2; round++)
            rows.add(new Object[]{u.getId(), t, 5 + round * 3, 15, "0", now, level, 1});
        jdbc.batchUpdate("insert into attempts (user_id, topic_id, score, total, answers, taken_at, difficulty, scored) "
                + "values (?,?,?,?,?,?,?,?)", rows);
        return batch;
    }

    // ---------- one run ----------

    private long runOnce(int requests, int threads, long seed, List<String> tokens, String adminToken, long topicId,
                         String loginEmail, String loginPw) throws Exception {
        return runOnce(requests, threads, seed, tokens, adminToken, topicId, loginEmail, loginPw, new ArrayList<>());
    }

    /** Runs `requests` workload items on `threads` threads; returns wall-clock nanoseconds. */
    private long runOnce(int requests, int threads, long seed, List<String> tokens, String adminToken, long topicId,
                         String loginEmail, String loginPw, List<Sample> sink) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        AtomicInteger next = new AtomicInteger();
        List<Sample> shared = Collections.synchronizedList(new ArrayList<>());
        long t0 = System.nanoTime();
        List<Future<?>> fs = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            final int tid = t;
            fs.add(pool.submit(() -> {
                Random rnd = new Random(seed * 31 + tid);
                while (next.getAndIncrement() < requests) {
                    String tok = tokens.get(rnd.nextInt(tokens.size()));
                    int p = rnd.nextInt(100);
                    if (p < 35) shared.add(timed("dashboard", "GET", "/api/me/dashboard", tok, null));
                    else if (p < 55) shared.add(timed("topicList", "GET", "/api/topics", tok, null));
                    else if (p < 65) shared.add(timed("topicPage", "GET", "/api/topics/" + topicId, tok, null));
                    else if (p < 80) quizAndSubmit(tok, topicId, shared);
                    else if (p < 90) shared.add(timed("mentorCohort", "GET", "/api/faculty/cohort", adminToken, null));
                    else if (p < 95) shared.add(timed("adminDeptView", "GET", "/api/hod/cohort", adminToken, null));
                    else shared.add(timed("login", "POST", "/api/auth/login", null,
                            "{\"email\":\"" + loginEmail + "\",\"password\":\"" + loginPw + "\"}"));
                }
                return null;
            }));
        }
        for (Future<?> f : fs) f.get();
        long wall = System.nanoTime() - t0;
        pool.shutdown();
        sink.addAll(shared);
        return wall;
    }

    private void quizAndSubmit(String tok, long topicId, List<Sample> sink) {
        long t0 = System.nanoTime();
        try {
            HttpResponse<String> q = send("GET", "/api/topics/" + topicId + "/quiz?level=BEGINNER", tok, null);
            sink.add(new Sample("quizFetch", System.nanoTime() - t0, q.statusCode() / 100 == 2, q.statusCode()));
            if (q.statusCode() / 100 != 2) return;
            JsonNode quiz = json.readTree(q.body());
            StringBuilder answers = new StringBuilder();
            for (JsonNode qu : quiz.get("questions")) {
                if (answers.length() > 0) answers.append(',');
                answers.append("{\"questionId\":").append(qu.get("id").asLong()).append(",\"selectedIndex\":0}");
            }
            String level = quiz.hasNonNull("level") ? "\"" + quiz.get("level").asText() + "\"" : "null";
            String section = quiz.hasNonNull("section") ? "\"" + quiz.get("section").asText() + "\"" : "null";
            String body = "{\"answers\":[" + answers + "],\"level\":" + level + ",\"section\":" + section + "}";
            sink.add(timed("attemptSubmit", "POST", "/api/topics/" + topicId + "/attempts", tok, body));
        } catch (Exception e) {
            sink.add(new Sample("quizFetch", System.nanoTime() - t0, false, -1));
        }
    }

    private Sample timed(String kind, String method, String path, String tok, String body) {
        long t0 = System.nanoTime();
        try {
            HttpResponse<String> r = send(method, path, tok, body);
            return new Sample(kind, System.nanoTime() - t0, r.statusCode() / 100 == 2, r.statusCode());
        } catch (Exception e) {
            return new Sample(kind, System.nanoTime() - t0, false, -1);
        }
    }

    private HttpResponse<String> send(String method, String path, String tok, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).timeout(Duration.ofSeconds(60));
        if (tok != null) b.header("Authorization", "Bearer " + tok);
        if (body != null) b.header("Content-Type", "application/json");
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    // ---------- statistics ----------

    private static long pct(List<Long> sorted, int p) {
        if (sorted.isEmpty()) return 0;
        int idx = (int) Math.ceil(p / 100.0 * sorted.size()) - 1;      // nearest-rank method
        return sorted.get(Math.max(0, Math.min(sorted.size() - 1, idx)));
    }
    private static double ms(long nanos) { return nanos / 1e6; }
    private static double round(double v) { return Math.round(v * 10) / 10.0; }
    private static double med(List<double[]> rows, int c) {
        double[] v = rows.stream().mapToDouble(r -> r[c]).sorted().toArray();
        return v.length % 2 == 1 ? v[v.length / 2] : (v[v.length / 2 - 1] + v[v.length / 2]) / 2;
    }
    private static double min(List<double[]> rows, int c) { return rows.stream().mapToDouble(r -> r[c]).min().orElse(0); }
    private static double max(List<double[]> rows, int c) { return rows.stream().mapToDouble(r -> r[c]).max().orElse(0); }
    private static Map<String, Object> stats(List<double[]> rows, int c) {
        return Map.of("median", round(med(rows, c) * (c == 4 ? 1000 : 1)) / (c == 4 ? 1000 : 1),
                "min", round(min(rows, c)), "max", round(max(rows, c)));
    }

    // ---------- environment record ----------

    private Map<String, Object> environment(int students, int runs, int requests) {
        Map<String, Object> e = new LinkedHashMap<>();
        Runtime rt = Runtime.getRuntime();
        e.put("os", System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")");
        e.put("cpuCores", rt.availableProcessors());
        e.put("cpuModel", cpuModel());
        e.put("jvm", System.getProperty("java.vm.name") + " " + System.getProperty("java.version"));
        e.put("jvmMaxHeapMb", rt.maxMemory() / (1024 * 1024));
        e.put("database", databaseDescription());
        String note = System.getProperty("benchmark.note");
        if (note != null && !note.isBlank()) e.put("note", note);
        e.put("departmentViewCacheSeconds", System.getProperty("benchmark.cache", "0"));
        e.put("transport", "real HTTP over loopback, embedded Tomcat, JDK HttpClient");
        e.put("students", students);
        e.put("attemptsPerStudent", 72);
        e.put("runsPerLevel", runs);
        e.put("requestsPerRun", requests);
        e.put("date", Instant.now().toString());
        return e;
    }

    /** Product, version and address of the database actually used (credentials and URL parameters are left out). */
    private String databaseDescription() {
        try (java.sql.Connection c = jdbc.getDataSource().getConnection()) {
            java.sql.DatabaseMetaData md = c.getMetaData();
            String url = md.getURL();
            int q = url.indexOf('?');
            if (q > 0) url = url.substring(0, q);
            return md.getDatabaseProductName() + " " + md.getDatabaseProductVersion() + " at " + url;
        } catch (Exception ex) {
            return "unknown (" + ex.getMessage() + ")";
        }
    }

    private static String cpuModel() {
        try {
            for (String l : Files.readAllLines(Path.of("/proc/cpuinfo"))) if (l.startsWith("model name")) return l.substring(l.indexOf(':') + 1).trim();
        } catch (Exception ignored) { }
        return "unknown";
    }

    private static String envMarkdown(Map<String, Object> e) {
        StringBuilder sb = new StringBuilder("Environment\n\n");
        e.forEach((k, v) -> sb.append("- ").append(k).append(": ").append(v).append('\n'));
        return sb.toString();
    }
}
