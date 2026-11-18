package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.CodingDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.CodingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Coding practice. Reading and running: any signed-in user. Submitting: students. Adding problems: mentors and the Admin (/api/faculty/**). */
@RestController
public class CodingController {

    private final CodingService coding;

    public CodingController(CodingService coding) {
        this.coding = coding;
    }

    @GetMapping("/api/coding/problems")
    public List<ProblemSummary> list(@AuthenticationPrincipal UserPrincipal me) {
        return coding.list(me);
    }

    @GetMapping("/api/coding/problems/{id}")
    public ProblemDetail get(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        return coding.get(me, id);
    }

    @GetMapping("/api/coding/problems/{id}/submissions")
    public List<SubmissionView> mine(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        return coding.mine(me, id);
    }

    @PostMapping("/api/coding/problems/{id}/run")
    public RunResult run(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody CodeRequest req) {
        return coding.run(me, id, req);
    }

    @PostMapping("/api/coding/problems/{id}/submit")
    public RunResult submit(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody CodeRequest req) {
        return coding.submit(me, id, req);
    }

    // staff: the /api/faculty/** security rule allows mentors and the Admin; a Department Admin (HOD) is excluded there
    @PostMapping("/api/faculty/coding/problems")
    @ResponseStatus(HttpStatus.CREATED)
    public ProblemSummary create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody ProblemInput in) {
        return coding.create(me, in);
    }

    @PutMapping("/api/faculty/coding/problems/{id}/active")
    public void active(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @RequestParam boolean value) {
        coding.setActive(me, id, value);
    }

    @DeleteMapping("/api/faculty/coding/problems/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        coding.delete(me, id);
    }
}
