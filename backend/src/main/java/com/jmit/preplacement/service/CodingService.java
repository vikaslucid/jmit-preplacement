package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.*;
import com.jmit.preplacement.dto.CodingDtos.*;
import com.jmit.preplacement.repository.*;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coding practice. Students read a problem, run their program against the sample cases, and submit it against all
 * cases (including hidden ones). The program itself is run by the sandboxed runner, never by this server.
 * Visibility follows the same department rule as topics: shared problems for everyone, others for their department.
 */
@Service
public class CodingService {

    static final Set<String> LANGUAGES = Set.of("python", "c", "cpp", "java");
    static final Set<String> LEVELS = Set.of("EASY", "MEDIUM", "HARD");
    static final int RUNS_PER_MINUTE = 12;

    private final CodingProblemRepository problems;
    private final CodingTestCaseRepository cases;
    private final CodingSubmissionRepository submissions;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final DepartmentScope scope;
    private final RunnerClient runner;
    private final Map<Long, Deque<Long>> recentRuns = new ConcurrentHashMap<>();

    public CodingService(CodingProblemRepository problems, CodingTestCaseRepository cases,
                         CodingSubmissionRepository submissions, UserRepository users, DepartmentRepository departments,
                         DepartmentScope scope, RunnerClient runner) {
        this.problems = problems;
        this.cases = cases;
        this.submissions = submissions;
        this.users = users;
        this.departments = departments;
        this.scope = scope;
        this.runner = runner;
    }

    // ---------- reading ----------

    @Transactional(readOnly = true)
    public List<ProblemSummary> list(UserPrincipal me) {
        Long dept = deptOf(me);
        boolean student = me.role() == Role.STUDENT;
        Set<Long> solved = student ? Set.copyOf(submissions.solvedProblemIds(me.id())) : Set.of();
        Set<Long> tried = student ? Set.copyOf(submissions.triedProblemIds(me.id())) : Set.of();
        return problems.findAllByOrderByIdAsc().stream()
                .filter(p -> student ? p.isActive() && visible(p, dept) : manageable(p, me, dept) || (p.isActive() && visible(p, dept)))
                .map(p -> new ProblemSummary(p.getId(), p.getTitle(), p.getDifficulty(), p.getTag(),
                        p.getDepartment() == null ? null : p.getDepartment().getCode(),
                        solved.contains(p.getId()), tried.contains(p.getId()), p.isActive()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProblemDetail get(UserPrincipal me, Long id) {
        CodingProblem p = readable(me, id);
        List<SampleCase> samples = cases.findByProblemIdOrderByPositionAsc(id).stream().filter(c -> !c.isHidden())
                .map(c -> new SampleCase(c.getInput(), c.getExpected())).toList();
        return new ProblemDetail(p.getId(), p.getTitle(), p.getStatement(), p.getDifficulty(), p.getTag(),
                p.getTimeLimitSeconds(), samples);
    }

    @Transactional(readOnly = true)
    public List<SubmissionView> mine(UserPrincipal me, Long problemId) {
        readable(me, problemId);
        return submissions.findByUserIdAndProblemIdOrderByIdDesc(me.id(), problemId, PageRequest.of(0, 10)).stream()
                .map(s -> new SubmissionView(s.getId(), s.getLanguage(), s.getVerdict(), s.getPassed(), s.getTotal(),
                        s.getMaxMs(), s.getCreatedAt(), s.getCode())).toList();
    }

    // ---------- running ----------

    /** Runs the program on the sample cases only. Nothing is saved. */
    public RunResult run(UserPrincipal me, Long id, CodeRequest req) {
        return execute(me, id, req, false);
    }

    /** Runs on every case and saves the result. Students only. */
    public RunResult submit(UserPrincipal me, Long id, CodeRequest req) {
        if (me.role() != Role.STUDENT) {
            throw ApiException.forbidden("Only students submit solutions. Use Run to try a program.");
        }
        return execute(me, id, req, true);
    }

    // not @Transactional on purpose: the runner call can take seconds and must not hold a database connection
    private RunResult execute(UserPrincipal me, Long id, CodeRequest req, boolean save) {
        String lang = req.language().toLowerCase();
        if (!LANGUAGES.contains(lang)) {
            throw ApiException.badRequest("Language must be python, c, cpp or java.");
        }
        if (lang.equals("java") && !req.code().contains("class Main")) {
            throw ApiException.badRequest("In Java the class must be named Main.");
        }
        CodingProblem p = readable(me, id);
        if (!p.isActive() && me.role() == Role.STUDENT) {
            throw ApiException.notFound("Problem not found");
        }
        List<CodingTestCase> all = cases.findByProblemIdOrderByPositionAsc(id);
        List<CodingTestCase> chosen = save ? all : all.stream().filter(c -> !c.isHidden()).toList();
        if (chosen.isEmpty()) {
            throw ApiException.badRequest("This problem has no test cases yet.");
        }
        throttle(me.id());

        RunnerClient.Report rep = runner.run(lang, req.code(),
                chosen.stream().map(c -> new RunnerClient.Case(c.getInput(), c.getExpected())).toList(), p.getTimeLimitSeconds());

        if (rep.compileError() != null) {
            return finish(me, p, lang, req.code(), save, "COMPILE_ERROR", 0, chosen.size(), 0, rep.compileError(), List.of());
        }
        List<CaseResult> shown = new ArrayList<>();
        int passed = 0, maxMs = 0;
        String verdict = "ACCEPTED";
        for (int i = 0; i < rep.outcomes().size(); i++) {
            RunnerClient.Outcome o = rep.outcomes().get(i);
            CodingTestCase c = chosen.get(i);
            maxMs = Math.max(maxMs, o.ms());
            if (o.status().equals("OK")) {
                passed++;
            } else if (verdict.equals("ACCEPTED")) {
                verdict = o.status();
            }
            shown.add(c.isHidden()
                    ? new CaseResult(i + 1, true, o.status(), o.ms(), null, null, null, null)
                    : new CaseResult(i + 1, false, o.status(), o.ms(), c.getInput(), c.getExpected(), o.output(),
                            o.error().isBlank() ? null : o.error()));
        }
        if (passed < chosen.size() && verdict.equals("ACCEPTED")) {
            verdict = "RUNTIME_ERROR";           // the runner stopped early without saying why; never call that accepted
        }
        return finish(me, p, lang, req.code(), save, verdict, passed, chosen.size(), maxMs, null, shown);
    }

    private RunResult finish(UserPrincipal me, CodingProblem p, String lang, String code, boolean save, String verdict,
                             int passed, int total, int maxMs, String compileError, List<CaseResult> shown) {
        Long submissionId = null;
        if (save) {
            CodingSubmission s = new CodingSubmission();
            s.setUser(users.getReferenceById(me.id()));
            s.setProblem(p);
            s.setLanguage(lang);
            s.setCode(code);
            s.setVerdict(verdict);
            s.setPassed(passed);
            s.setTotal(total);
            s.setMaxMs(maxMs);
            submissionId = submissions.save(s).getId();
        }
        return new RunResult(verdict, passed, total, maxMs, compileError, shown, submissionId);
    }

    /** At most {@value #RUNS_PER_MINUTE} runs a minute per person, so one student cannot hog the small runner. */
    private void throttle(Long userId) {
        long now = System.currentTimeMillis();
        Deque<Long> q = recentRuns.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > 60_000) {
                q.pollFirst();
            }
            if (q.size() >= RUNS_PER_MINUTE) {
                throw ApiException.tooManyRequests("Too many runs. Wait a minute and try again.");
            }
            q.addLast(now);
        }
    }

    // ---------- staff: add, hide, delete ----------

    @Transactional
    public ProblemSummary create(UserPrincipal me, ProblemInput in) {
        Long dept = scope.of(me);                         // null for the Admin
        Department target = null;
        if (dept == null) {
            if (in.departmentId() != null) {
                target = departments.findById(in.departmentId()).orElseThrow(() -> ApiException.notFound("Department not found"));
            }                                              // Admin without a department: shared problem
        } else {
            target = departments.getReferenceById(dept);
        }
        String level = in.difficulty() == null ? "EASY" : in.difficulty().toUpperCase();
        if (!LEVELS.contains(level)) {
            throw ApiException.badRequest("Difficulty must be EASY, MEDIUM or HARD.");
        }
        long samples = in.tests().stream().filter(t -> !t.hidden()).count();
        if (samples < 1 || in.tests().size() < 2) {
            throw ApiException.badRequest("Add at least one sample case (shown to students) and one more case.");
        }
        int limit = in.timeLimitSeconds() == null ? 2 : Math.max(1, Math.min(5, in.timeLimitSeconds()));
        CodingProblem p = new CodingProblem();
        p.setTitle(in.title().trim());
        p.setStatement(in.statement());
        p.setDifficulty(level);
        p.setTag(in.tag() == null || in.tag().isBlank() ? null : in.tag().trim());
        p.setTimeLimitSeconds(limit);
        p.setDepartment(target);
        problems.save(p);
        int pos = 0;
        for (TestCaseInput t : in.tests()) {
            CodingTestCase c = new CodingTestCase();
            c.setProblem(p);
            c.setInput(t.input());
            c.setExpected(t.expected());
            c.setHidden(t.hidden());
            c.setPosition(pos++);
            cases.save(c);
        }
        return new ProblemSummary(p.getId(), p.getTitle(), p.getDifficulty(), p.getTag(),
                target == null ? null : target.getCode(), false, false, true);
    }

    @Transactional
    public void setActive(UserPrincipal me, Long id, boolean active) {
        manageOrThrow(me, id).setActive(active);
    }

    @Transactional
    public void delete(UserPrincipal me, Long id) {
        CodingProblem p = manageOrThrow(me, id);
        submissions.deleteByProblemId(id);
        cases.deleteByProblemId(id);
        problems.delete(p);
    }

    // ---------- access rules ----------

    private Long deptOf(UserPrincipal me) {
        if (me.role() == Role.STUDENT) {
            return users.findById(me.id()).map(User::departmentId).orElse(null);
        }
        return scope.of(me);
    }

    private static boolean visible(CodingProblem p, Long dept) {
        return p.departmentId() == null || p.departmentId().equals(dept);
    }

    /** Admin manages everything; a mentor or HOD manages problems of their own department (not shared ones). */
    private static boolean manageable(CodingProblem p, UserPrincipal me, Long dept) {
        return DepartmentScope.isAdmin(me) || (p.departmentId() != null && p.departmentId().equals(dept));
    }

    private CodingProblem readable(UserPrincipal me, Long id) {
        CodingProblem p = problems.findById(id).orElseThrow(() -> ApiException.notFound("Problem not found"));
        Long dept = deptOf(me);
        boolean ok = me.role() == Role.STUDENT ? p.isActive() && visible(p, dept)
                : DepartmentScope.isAdmin(me) || visible(p, dept);
        if (!ok) {
            throw ApiException.notFound("Problem not found");
        }
        return p;
    }

    private CodingProblem manageOrThrow(UserPrincipal me, Long id) {
        CodingProblem p = problems.findById(id).orElseThrow(() -> ApiException.notFound("Problem not found"));
        if (me.role() == Role.STUDENT || !manageable(p, me, deptOf(me))) {
            throw ApiException.notFound("Problem not found");
        }
        return p;
    }
}
