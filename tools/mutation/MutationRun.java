import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;
import java.util.stream.Stream;

/**
 * Mutation check of the access-control tests.
 *
 * It injects one deliberate fault at a time into a COPY of the backend (your working files are never changed),
 * runs the access-control test classes, and records whether the tests caught the fault.
 *
 *   java tools/mutation/MutationRun.java --dry     checks that every fault still matches the source exactly once
 *   java tools/mutation/MutationRun.java           runs all faults (about 30 to 45 minutes)
 *
 * Options (used for the second pass over the faults the first pass did not catch):
 *   --only=O3,O9,O13,D2          run only these faults
 *   --tests=A,B                  use these test classes instead of the three above
 *   --out=mutation-second-pass   write docs/evidence/<name>.csv and .md instead of mutation-results.*
 *
 * Run it from the repository root. Needs Java 17 and Maven on the PATH, like the normal build.
 * Results go to docs/evidence/mutation-results.csv and mutation-results.md.
 */
public class MutationRun {

    static String TESTS = "AccessControlMatrixTest,SecurityNegativeTest,DepartmentIsolationTest";
    static String OUT = "mutation-results";   // output file name (without extension)
    static final String SRC = "src/main/java/com/jmit/preplacement/";

    record Mutant(String id, String layer, String description, String file, Pattern pattern, String replacement, int expected) {}

    static Mutant lit(String id, String layer, String desc, String file, String from, String to) {
        return litN(id, layer, desc, file, from, to, 1);
    }

    /** Same, for a line that appears in several places and is changed in all of them. */
    static Mutant litN(String id, String layer, String desc, String file, String from, String to, int expected) {
        return new Mutant(id, layer, desc, SRC + file, Pattern.compile(Pattern.quote(from)), Matcher.quoteReplacement(to), expected);
    }

    /** Removes the "is this your own mentee" condition from the named method. */
    static Mutant dropOwnMenteeCheck(String id, String desc, String method) {
        Pattern p = Pattern.compile("(" + method + "\\(UserPrincipal me, Long studentId\\) \\{.*?)\\s*\\|\\| !s\\.getMentor\\(\\)\\.getId\\(\\)\\.equals\\(me\\.id\\(\\)\\)", Pattern.DOTALL);
        return new Mutant(id, "object rule", desc, SRC + "service/MentorService.java", p, "$1", 1);
    }

    static List<Mutant> mutants() {
        String sc = "config/SecurityConfig.java";
        List<Mutant> m = new ArrayList<>();
        // URL rules
        m.add(lit("U1", "URL rule", "HOD URLs open to every logged-in user", sc,
                ".requestMatchers(\"/api/hod/**\").hasAnyRole(\"HOD\", \"VIEWER\")", ".requestMatchers(\"/api/hod/**\").authenticated()"));
        m.add(lit("U2", "URL rule", "HOD URLs also admit mentors", sc,
                ".requestMatchers(\"/api/hod/**\").hasAnyRole(\"HOD\", \"VIEWER\")", ".requestMatchers(\"/api/hod/**\").hasAnyRole(\"HOD\", \"VIEWER\", \"FACULTY\")"));
        m.add(lit("U3", "URL rule", "HOD URLs wrongly refuse the department head (VIEWER)", sc,
                ".requestMatchers(\"/api/hod/**\").hasAnyRole(\"HOD\", \"VIEWER\")", ".requestMatchers(\"/api/hod/**\").hasAnyRole(\"HOD\")"));
        m.add(lit("U4", "URL rule", "Creating notices open to every logged-in user", sc,
                "HttpMethod.POST, \"/api/notices\").hasAnyRole(\"HOD\", \"VIEWER\")", "HttpMethod.POST, \"/api/notices\").authenticated()"));
        m.add(lit("U5", "URL rule", "Editing notices open to every logged-in user", sc,
                "HttpMethod.PUT, \"/api/notices/*\", \"/api/notices/*/closed\").hasAnyRole(\"HOD\", \"VIEWER\")",
                "HttpMethod.PUT, \"/api/notices/*\", \"/api/notices/*/closed\").authenticated()"));
        m.add(lit("U6", "URL rule", "Deleting notices open to every logged-in user", sc,
                "HttpMethod.DELETE, \"/api/notices/*\").hasAnyRole(\"HOD\", \"VIEWER\")", "HttpMethod.DELETE, \"/api/notices/*\").authenticated()"));
        m.add(lit("U7", "URL rule", "Coding-pack staff URLs open to every logged-in user", sc,
                ".requestMatchers(\"/api/faculty/coding/**\").hasAnyRole(\"FACULTY\", \"HOD\", \"VIEWER\")", ".requestMatchers(\"/api/faculty/coding/**\").authenticated()"));
        m.add(lit("U8", "URL rule", "Mentor URLs also admit students", sc,
                ".requestMatchers(\"/api/faculty/**\").hasAnyRole(\"FACULTY\", \"HOD\")", ".requestMatchers(\"/api/faculty/**\").hasAnyRole(\"FACULTY\", \"HOD\", \"STUDENT\")"));
        m.add(lit("U9", "URL rule", "All /api URLs open without login", sc,
                ".requestMatchers(\"/api/**\").authenticated()", ".requestMatchers(\"/api/**\").permitAll()"));
        // Authentication
        m.add(lit("A1", "authentication", "Every authenticated user is given the HOD role", "security/JwtAuthFilter.java",
                ": List.of(new SimpleGrantedAuthority(\"ROLE_\" + user.effectiveRole().name()));", ": List.of(new SimpleGrantedAuthority(\"ROLE_HOD\"));"));
        // Object rules
        m.add(lit("O1", "object rule", "Anyone may manage departments (admin check removed)", "service/DepartmentService.java",
                "if (!DepartmentScope.isAdmin(me)) throw ApiException.forbidden(\"Only the Admin can manage departments.\");",
                "if (false) throw ApiException.forbidden(\"Only the Admin can manage departments.\");"));
        m.add(lit("O2", "object rule", "Anyone may move people between departments", "service/MentorService.java",
                "if (!DepartmentScope.isAdmin(me)) throw ApiException.forbidden(\"Only the Admin can move people between departments.\");",
                "if (false) throw ApiException.forbidden(\"Only the Admin can move people between departments.\");"));
        m.add(dropOwnMenteeCheck("O3", "Mentor may remove any student (own-mentee check removed)", "removeMentee"));
        m.add(dropOwnMenteeCheck("O4", "Mentor may reset any student's password (own-mentee check removed)", "resetMenteePassword"));
        m.add(dropOwnMenteeCheck("O5", "Mentor may read or delete any student (own-mentee check removed)", "ownMentee"));
        m.add(lit("O6", "object rule", "Mentor may open any student's insight page", "service/InsightService.java",
                "(!anyStudent && (s.getMentor() == null || !s.getMentor().getId().equals(me.id())))", "(false)"));
        m.add(lit("O7", "object rule", "Mentor may nudge any student", "service/NudgeService.java",
                "(!anyStudent && (s.getMentor() == null || !s.getMentor().getId().equals(me.id())))", "(false)"));
        m.add(lit("O8", "object rule", "Department isolation removed (everyone sees every department)", "service/DepartmentScope.java",
                "return mine == null || mine.equals(target.departmentId());", "return true;"));
        m.add(lit("O9", "object rule", "Department head may reset another head's password", "service/MentorService.java",
                "if (me.role() != Role.HOD && (u.isHead() || u.isViewer())) {", "if (false) {"));
        m.add(lit("O10", "object rule", "Department head may create another head", "service/MentorService.java",
                "if (Boolean.TRUE.equals(in.viewOnly()) && me.role() != Role.HOD) {", "if (false) {"));
        m.add(litN("O11", "object rule", "A non-admin may widen the cohort view with ?departmentId= (JSON and CSV)", "service/MentorService.java",
                "if (deptId == null) deptId = departmentId;", "if (departmentId != null) deptId = departmentId;", 2));
        m.add(lit("O12", "object rule", "Cohort view of another department's mentor allowed", "service/MentorService.java",
                "scope.require(me, requireMentor(mentorId), \"Mentor not found\");", "requireMentor(mentorId);"));
        m.add(lit("O13", "object rule", "Department head may manage other heads", "service/MentorService.java",
                "if (target.isViewer()) return me.role() == Role.HOD;", "if (target.isViewer()) return true;"));
        m.add(lit("O14", "object rule", "Mentor may record placements for any student", "service/PlacementService.java",
                "return student.getMentor() != null && student.getMentor().getId().equals(me.id());", "return true;"));
        // Lockout
        m.add(lit("L1", "lockout", "Lockout threshold raised from 5 to 500", "service/LoginAttemptService.java",
                "static final int MAX_FAILURES = 5;", "static final int MAX_FAILURES = 500;"));
        m.add(lit("L2", "lockout", "Lock lasts zero time", "service/LoginAttemptService.java",
                "static final Duration LOCK = Duration.ofMinutes(15);", "static final Duration LOCK = Duration.ZERO;"));
        // Audit
        m.add(lit("D1", "audit", "Lockout no longer written to the audit trail", "service/AuthService.java",
                "audit.record(\"login.locked\", key, \"Locked for 15 minutes after repeated wrong passwords\");", ";"));
        m.add(lit("D2", "audit", "Mentee removal no longer audited", "service/MentorService.java",
                "audit.record(\"mentee.remove\", s.getEmail(), \"Removed by \" + me.email());", ";"));
        return m;
    }

    public static void main(String[] args) throws Exception {
        boolean dry = Arrays.asList(args).contains("--dry");
        Path repo = Paths.get("").toAbsolutePath();
        Path backend = repo.resolve("backend");
        if (!Files.isDirectory(backend.resolve("src"))) {
            System.err.println("Run this from the repository root (the folder that contains 'backend').");
            System.exit(2);
        }
        List<Mutant> all = mutants();
        // optional: --only=O3,O9  --tests=ApiIntegrationTest (replaces the test classes)  --out=name (result file name)
        for (String a : args) {
            if (a.startsWith("--tests=")) TESTS = a.substring(8);
            if (a.startsWith("--out=")) OUT = a.substring(6);
            if (a.startsWith("--only=")) {
                Set<String> ids = new HashSet<>(Arrays.asList(a.substring(7).split(",")));
                all = all.stream().filter(m -> ids.contains(m.id())).toList();
            }
        }

        // 1. every fault must match exactly once
        int bad = 0;
        for (Mutant mu : all) {
            Path f = backend.resolve(mu.file());
            String text = Files.readString(f, StandardCharsets.UTF_8);
            Matcher mt = mu.pattern().matcher(text);
            int n = 0;
            while (mt.find()) n++;
            System.out.printf("%-4s %-15s matches=%d  %s%n", mu.id(), mu.layer(), n, mu.description());
            if (n != mu.expected()) bad++;
        }
        if (bad > 0) {
            System.err.println(bad + " fault(s) do not match the expected number of times. Nothing was run.");
            System.exit(3);
        }
        if (dry) {
            System.out.println("Dry run OK: all " + all.size() + " faults match as expected.");
            return;
        }

        // 2. copy the backend (without target) to a work folder
        Path work = Files.createTempDirectory("mutation-run").resolve("backend");
        copyTree(backend, work);
        System.out.println("Working copy: " + work);

        // 3. baseline must pass
        List<String[]> rows = new ArrayList<>();
        Result base = runTests(work);
        System.out.println("Baseline: " + base.status + " (" + base.seconds + " s)");
        if (!base.status.equals("PASS")) {
            System.err.println("The unchanged code does not pass these tests, so mutation results would mean nothing. Stopping.");
            System.exit(4);
        }

        // 4. each fault
        for (Mutant mu : all) {
            Path f = work.resolve(mu.file());
            String original = Files.readString(f, StandardCharsets.UTF_8);
            String mutated = mu.pattern().matcher(original).replaceAll(mu.replacement());
            Files.writeString(f, mutated, StandardCharsets.UTF_8);
            Result r;
            try {
                r = runTests(work);
            } finally {
                Files.writeString(f, original, StandardCharsets.UTF_8);
            }
            String verdict = r.status.equals("PASS") ? "SURVIVED" : r.status.equals("COMPILE_ERROR") ? "INVALID" : "KILLED";
            System.out.printf("%-4s %-9s %4d s  %s%n", mu.id(), verdict, r.seconds, String.join("; ", r.failing));
            rows.add(new String[]{mu.id(), mu.layer(), mu.description(), mu.file(), verdict,
                    String.join("; ", r.failing.subList(0, Math.min(3, r.failing.size()))), String.valueOf(r.failing.size()), String.valueOf(r.seconds)});
            writeResults(repo, rows, base);   // written after every fault so an interruption loses nothing
        }
        System.out.println("Done. See docs/evidence/" + OUT + ".md");
    }

    record Result(String status, long seconds, List<String> failing) {}

    static Result runTests(Path dir) throws IOException, InterruptedException {
        boolean win = System.getProperty("os.name").toLowerCase().contains("win");
        List<String> cmd = new ArrayList<>();
        if (win) { cmd.add("cmd"); cmd.add("/c"); }
        cmd.addAll(List.of("mvn", "-B", "test", "-Dtest=" + TESTS, "-Dsurefire.failIfNoSpecifiedTests=false"));
        Path log = Files.createTempFile("mutation-mvn", ".log");
        long t0 = System.nanoTime();
        Process p = new ProcessBuilder(cmd).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(20, TimeUnit.MINUTES)) { p.destroyForcibly(); return new Result("TIMEOUT", 1200, List.of("timeout")); }
        long secs = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - t0);
        String out = Files.readString(log, StandardCharsets.UTF_8);
        if (p.exitValue() == 0) return new Result("PASS", secs, List.of());
        if (out.contains("COMPILATION ERROR")) return new Result("COMPILE_ERROR", secs, List.of());
        List<String> failing = new ArrayList<>();
        Matcher m = Pattern.compile("^\\[ERROR\\]\\s{2,}([A-Za-z0-9_.$]+?)(?::\\d+| »|\\s).*$", Pattern.MULTILINE).matcher(out);
        while (m.find()) if (!failing.contains(m.group(1))) failing.add(m.group(1));
        if (failing.isEmpty()) failing.add("build failed (see log)");
        return new Result("FAIL", secs, failing);
    }

    static void copyTree(Path from, Path to) throws IOException {
        try (Stream<Path> s = Files.walk(from)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path rel = from.relativize(p);
                if (rel.toString().startsWith("target")) continue;
                Path dest = to.resolve(rel.toString());
                if (Files.isDirectory(p)) Files.createDirectories(dest);
                else { Files.createDirectories(dest.getParent()); Files.copy(p, dest, StandardCopyOption.REPLACE_EXISTING); }
            }
        }
    }

    static void writeResults(Path repo, List<String[]> rows, Result base) throws IOException {
        Path dir = repo.resolve("docs/evidence");
        Files.createDirectories(dir);
        StringBuilder csv = new StringBuilder("id,layer,description,file,result,first_failing_tests,failing_test_count,seconds\n");
        StringBuilder md = new StringBuilder();
        int killed = 0, survived = 0, invalid = 0;
        for (String[] r : rows) {
            csv.append(String.join(",", Arrays.stream(r).map(x -> "\"" + x.replace("\"", "\"\"") + "\"").toList())).append('\n');
            switch (r[4]) { case "KILLED" -> killed++; case "SURVIVED" -> survived++; default -> invalid++; }
        }
        md.append("# Mutation check of the access-control tests\n\n");
        md.append("Test classes run for every fault: ").append(TESTS.replace(",", ", ")).append(".\n");
        md.append("Unchanged code: ").append(base.status).append(" in ").append(base.seconds).append(" s.\n\n");
        md.append("Faults injected: ").append(rows.size()).append("; caught (KILLED): ").append(killed)
          .append("; not caught (SURVIVED): ").append(survived).append("; did not compile (INVALID): ").append(invalid).append(".\n\n");
        md.append("| ID | Layer | Fault injected | Result | Tests that failed (first 3) |\n|---|---|---|---|---|\n");
        for (String[] r : rows) md.append("| ").append(r[0]).append(" | ").append(r[1]).append(" | ").append(r[2])
                .append(" | ").append(r[4]).append(" | ").append(r[5].isEmpty() ? "-" : r[5]).append(" |\n");
        Files.writeString(dir.resolve(OUT + ".csv"), csv.toString(), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve(OUT + ".md"), md.toString(), StandardCharsets.UTF_8);
    }
}
