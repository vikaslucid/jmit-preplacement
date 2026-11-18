package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.CohortDtos.CohortResponse;
import com.jmit.preplacement.dto.InsightDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.AuditService;
import com.jmit.preplacement.service.CsvExport;
import com.jmit.preplacement.service.InsightService;
import com.jmit.preplacement.service.MentorService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Progress, student detail, mentor notes and CSV reports.
 * Mentors reach their own mentees under /api/faculty; the admin reaches every student under /api/hod
 * (that prefix is admin-only in SecurityConfig). Every student reads only their own progress under /api/me.
 */
@RestController
public class InsightController {

    private final InsightService insight;
    private final MentorService mentors;
    private final AuditService audit;
    private final com.jmit.preplacement.service.PlacementService placementService;

    public InsightController(InsightService insight, MentorService mentors, AuditService audit,
                             com.jmit.preplacement.service.PlacementService placementService) {
        this.placementService = placementService;
        this.insight = insight;
        this.mentors = mentors;
        this.audit = audit;
    }

    // ----- the person's own progress -----

    @GetMapping("/api/me/progress")
    public ProgressView myProgress(@AuthenticationPrincipal UserPrincipal me) {
        return insight.progress(me.id());
    }

    // ----- a mentor and their own mentees -----

    @GetMapping("/api/faculty/mentees/{id}/detail")
    public StudentDetail menteeDetail(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        return insight.detail(me, id, false);
    }

    @PostMapping("/api/faculty/mentees/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteView addMenteeNote(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                                  @Valid @RequestBody NoteInput in) {
        return insight.addNote(me, id, false, in);
    }

    @PutMapping("/api/faculty/notes/{noteId}/done")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void noteDone(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long noteId,
                         @RequestBody DoneInput in) {
        insight.setDone(me, noteId, in.done());
    }

    @GetMapping("/api/faculty/followups")
    public List<DueFollowUp> followUps(@AuthenticationPrincipal UserPrincipal me) {
        return insight.due(me);
    }

    @GetMapping(value = "/api/faculty/cohort.csv", produces = "text/csv")
    public ResponseEntity<String> myCsv(@AuthenticationPrincipal UserPrincipal me,
                                        @RequestParam(required = false) String band,
                                        @RequestParam(required = false) String batch,
                                        @RequestParam(required = false) String sort) {
        CohortResponse c = mentors.myCohort(me, band, batch, sort);
        audit.record("report.export", "my mentees", c.students().size() + " rows");
        return csv(CsvExport.students(c.students()), "my-mentees.csv");
    }

    // ----- the admin and every student -----

    @GetMapping("/api/hod/students/{id}/detail")
    public StudentDetail studentDetail(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        return insight.detail(me, id, true);
    }

    @PostMapping("/api/hod/students/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteView addStudentNote(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                                   @Valid @RequestBody NoteInput in) {
        return insight.addNote(me, id, true, in);
    }

    @GetMapping(value = "/api/hod/cohort.csv", produces = "text/csv")
    public ResponseEntity<String> departmentCsv(@AuthenticationPrincipal UserPrincipal me,
                                                @RequestParam(required = false) Long departmentId,
                                                @RequestParam(required = false) Long mentorId,
                                                @RequestParam(required = false, defaultValue = "false") boolean unassigned,
                                                @RequestParam(required = false) String band,
                                                @RequestParam(required = false) String batch,
                                                @RequestParam(required = false) String sort) {
        CohortResponse c = mentors.departmentCohort(me, mentorId, unassigned, band, batch, sort, null, null, null, null, departmentId);
        audit.record("report.export", "department", c.students().size() + " rows");
        return csv(CsvExport.students(c.students()), "department.csv");
    }

    /** Placement offers in scope as a spreadsheet file (Admin: all, HOD: own department). */
    @GetMapping(value = "/api/hod/placements.csv", produces = "text/csv")
    public ResponseEntity<String> placementsCsv(@AuthenticationPrincipal UserPrincipal me,
                                                @RequestParam(required = false) Long departmentId) {
        var rows = placementService.list(me, departmentId);
        audit.record("report.export", "placements", rows.size() + " rows");
        return csv(CsvExport.placements(rows), "placements.csv");
    }

    private static ResponseEntity<String> csv(String body, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(body);
    }
}
