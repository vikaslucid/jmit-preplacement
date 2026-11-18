package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.CohortDtos.CohortResponse;
import com.jmit.preplacement.dto.MentorDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.MentorService;
import com.jmit.preplacement.service.NudgeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Mentor endpoints (mentors and the HOD). Access is enforced in SecurityConfig for the whole /api/faculty/** path.
 * Everything here is limited to the caller's own mentees.
 */
@RestController
@RequestMapping("/api/faculty")
public class FacultyController {

    private final MentorService mentors;
    private final NudgeService nudges;
    private final com.jmit.preplacement.service.BulkEnrolService bulk;

    public FacultyController(MentorService mentors, NudgeService nudges,
                             com.jmit.preplacement.service.BulkEnrolService bulk) {
        this.bulk = bulk;
        this.mentors = mentors;
        this.nudges = nudges;
    }

    @GetMapping("/cohort")
    public CohortResponse cohort(@AuthenticationPrincipal UserPrincipal me,
                                 @RequestParam(required = false) String band,
                                 @RequestParam(required = false) String batch,
                                 @RequestParam(required = false) String sort,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(required = false) String inactive,
                                 @RequestParam(required = false) Integer page,
                                 @RequestParam(required = false) Integer size) {
        return mentors.myCohort(me, band, batch, sort, q, inactive, page, size);
    }

    @GetMapping("/pending")
    public java.util.List<PendingStudent> pending(@AuthenticationPrincipal UserPrincipal me) {
        return mentors.pending(me);
    }

    @PutMapping("/mentees/{studentId}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approve(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        mentors.approve(me, studentId);
    }

    @DeleteMapping("/mentees/{studentId}/signup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        mentors.reject(me, studentId);
    }

    @PostMapping("/mentees")
    @ResponseStatus(HttpStatus.CREATED)
    public MenteeResult addMentee(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody MenteeInput in) {
        return mentors.addMentee(me, in);
    }

    /** Add many students at once from a pasted list. */
    @PostMapping("/mentees/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public BulkResult addMany(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody BulkInput in) {
        return bulk.enrol(me, in);
    }

    @PostMapping("/mentees/{studentId}/password-reset")
    public com.jmit.preplacement.dto.AuthDtos.TempCredentials resetPassword(
            @AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        return mentors.resetMenteePassword(me, studentId);
    }

    @PostMapping("/mentees/{studentId}/nudge")
    public NudgeService.NudgeResult nudge(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        return nudges.nudge(me, studentId, false);
    }

    @PutMapping("/mentees/{studentId}")
    public MenteeResult editMentee(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId,
                                   @Valid @RequestBody AccountEdit in) {
        return mentors.editMentee(me, studentId, in);
    }

    @DeleteMapping("/mentees/{studentId}/account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMentee(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        mentors.deleteMentee(me, studentId);
    }

    @DeleteMapping("/mentees/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMentee(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        mentors.removeMentee(me, studentId);
    }
}
