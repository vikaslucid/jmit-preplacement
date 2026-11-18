package com.jmit.preplacement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** Request and response shapes for coding practice. Hidden test cases never appear in any response. */
public final class CodingDtos {
    private CodingDtos() { }

    public record ProblemSummary(Long id, String title, String difficulty, String tag, String department,
                                 boolean solved, boolean tried, boolean active) { }

    public record SampleCase(String input, String expected) { }

    public record ProblemDetail(Long id, String title, String statement, String difficulty, String tag,
                                int timeLimitSeconds, List<SampleCase> samples) { }

    public record CodeRequest(@NotBlank @Size(max = 10) String language, @NotBlank @Size(max = 20000) String code) { }

    /** One test's outcome. input/expected/output are filled only for sample (non-hidden) cases. */
    public record CaseResult(int number, boolean hidden, String status, int ms, String input, String expected,
                             String output, String error) { }

    /** verdict: ACCEPTED, WRONG_ANSWER, TIME_LIMIT, RUNTIME_ERROR, COMPILE_ERROR. */
    public record RunResult(String verdict, int passed, int total, int maxMs, String compileError,
                            List<CaseResult> cases, Long submissionId) { }

    public record SubmissionView(Long id, String language, String verdict, int passed, int total, int maxMs,
                                 Instant createdAt, String code) { }

    public record TestCaseInput(@NotNull String input, @NotNull String expected, boolean hidden) { }

    public record ProblemInput(@NotBlank @Size(max = 150) String title, @NotBlank @Size(max = 8000) String statement,
                               String difficulty, @Size(max = 60) String tag, Integer timeLimitSeconds,
                               Long departmentId, @NotEmpty @Size(max = 30) List<@Valid TestCaseInput> tests) { }
}
