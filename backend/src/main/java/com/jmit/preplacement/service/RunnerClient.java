package com.jmit.preplacement.service;

import java.util.List;

/** Talks to the sandboxed code runner. An interface so tests can use a fake instead of real compilers. */
public interface RunnerClient {

    record Case(String input, String expected) { }

    /** status is OK, WRONG_ANSWER, TIME_LIMIT or RUNTIME_ERROR. */
    record Outcome(String status, int ms, String output, String error) { }

    /** compileError is null when the program compiled; outcomes may be shorter than the test list (stopped early). */
    record Report(String compileError, List<Outcome> outcomes) { }

    Report run(String language, String code, List<Case> tests, int timeLimitSeconds);
}
