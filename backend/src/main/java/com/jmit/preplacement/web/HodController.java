package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.CohortDtos.CohortResponse;
import com.jmit.preplacement.dto.MentorDtos.*;
import com.jmit.preplacement.dto.AuthDtos.TempCredentials;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.AuditService;
import com.jmit.preplacement.service.MentorService;
import com.jmit.preplacement.service.UserDataService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Head-of-department endpoints. Access is enforced in SecurityConfig for the whole /api/hod/** path. */
@RestController
@RequestMapping("/api/hod")
public class HodController {

    private final MentorService mentors;
    private final AuditService audit;
    private final UserDataService userData;
    private final com.jmit.preplacement.service.NudgeService nudges;
    private final com.jmit.preplacement.service.PlacementService placementService;

    public HodController(MentorService mentors, AuditService audit, UserDataService userData,
                         com.jmit.preplacement.service.NudgeService nudges,
                         com.jmit.preplacement.service.PlacementService placementService) {
        this.placementService = placementService;
        this.nudges = nudges;
        this.mentors = mentors;
        this.audit = audit;
        this.userData = userData;
    }

    @GetMapping("/audit")
    public AuditService.AuditPage audit(@AuthenticationPrincipal UserPrincipal me,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "50") int size,
                                        @RequestParam(required = false) String action) {
        // The audit trail spans every department, so only the college-level Admin may read it.
        if (!com.jmit.preplacement.service.DepartmentScope.isAdmin(me)) {
            throw com.jmit.preplacement.service.ApiException.forbidden("Only the Admin can read the audit trail.");
        }
        return audit.list(page, size, action);
    }

    @PostMapping("/users/{userId}/password-reset")
    public TempCredentials resetPassword(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long userId) {
        return mentors.resetAnyPassword(me, userId);
    }

    @PostMapping("/students/{studentId}/nudge")
    public com.jmit.preplacement.service.NudgeService.NudgeResult nudge(
            @AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        return nudges.nudge(me, studentId, true);
    }

    @DeleteMapping("/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        userData.deleteByHod(me, studentId);
    }

    @GetMapping("/pending")
    public List<PendingStudent> pending(@AuthenticationPrincipal UserPrincipal me) {
        return mentors.pending(me);
    }

    @PutMapping("/students/{studentId}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approve(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        mentors.approve(me, studentId);
    }

    @DeleteMapping("/students/{studentId}/signup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId) {
        mentors.reject(me, studentId);
    }

    @PutMapping("/users/{userId}")
    public MenteeResult edit(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long userId,
                             @Valid @RequestBody AccountEdit in) {
        return mentors.editAccount(me, userId, in);
    }

    @DeleteMapping("/mentors/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMentor(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long userId) {
        mentors.deleteStaff(me, userId);
    }

    @GetMapping("/mentors")
    public List<MentorSummary> mentors(@AuthenticationPrincipal UserPrincipal me,
                                       @RequestParam(required = false) Long departmentId) {
        return mentors.mentors(me, departmentId);
    }

    @PostMapping("/mentors")
    @ResponseStatus(HttpStatus.CREATED)
    public MentorCreated createMentor(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody MentorInput in) {
        return mentors.createMentor(me, in);
    }

    @GetMapping("/cohort")
    public CohortResponse cohort(@AuthenticationPrincipal UserPrincipal me,
                                 @RequestParam(required = false) Long departmentId,
                                 @RequestParam(required = false) Long mentorId,
                                 @RequestParam(defaultValue = "false") boolean unassigned,
                                 @RequestParam(required = false) String band,
                                 @RequestParam(required = false) String batch,
                                 @RequestParam(required = false) String sort,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(required = false) String inactive,
                                 @RequestParam(required = false) Integer page,
                                 @RequestParam(required = false) Integer size) {
        return mentors.departmentCohort(me, mentorId, unassigned, band, batch, sort, q, inactive, page, size, departmentId);
    }

    @PutMapping("/students/{studentId}/mentor")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long studentId,
                       @RequestBody AssignRequest in) {
        mentors.assign(me, studentId, in.mentorId());
    }

    /** Placement numbers per department (Admin: all and college total; HOD: own department). */
    @GetMapping("/placements/stats")
    public com.jmit.preplacement.dto.PlacementDtos.StatsResponse placementStats(@AuthenticationPrincipal UserPrincipal me) {
        return placementService.stats(me);
    }

    /** Super admin (any department) or HOD (own department): nominate a mentor as department admin, or step one down. */
    @PutMapping("/users/{userId}/department-admin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void departmentAdmin(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long userId,
                                @RequestBody DepartmentAdminChange in) {
        mentors.setDepartmentAdmin(me, userId, in.admin());
    }

    /** Admin only: move a student or mentor to another department. */
    @PutMapping("/users/{userId}/department")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveDepartment(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long userId,
                               @RequestBody DepartmentMove in) {
        mentors.moveDepartment(me, userId, in.departmentId());
    }
}
