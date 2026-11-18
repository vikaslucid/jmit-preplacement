package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response shapes for mentees (added by a mentor) and mentors (managed by the HOD). */
public final class MentorDtos {
    private MentorDtos() { }

    /** A mentor adds a mentee by email. name is only needed when the student has no account yet. */
    public record MenteeInput(
            @NotBlank @Email @Size(max = 190) String email,
            @Size(max = 100) String name,
            @Size(max = 40) String batch,
            Long departmentId) { }

    /** created=true means a new account was made, and temporaryPassword is shown once so it can be handed over. */
    public record MenteeResult(Long studentId, String name, String email, String batch, boolean created,
                               String temporaryPassword) { }

    /** Makes a mentor a department admin (HOD) or turns an HOD back into a mentor. */
    public record DepartmentAdminChange(boolean admin) { }

    /** Admin moves a person to another department. */
    public record DepartmentMove(Long departmentId) { }

    /** viewOnly=true creates an HOD account (head of department). Only the Admin may do that. */
    public record MentorInput(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 190) String email,
                              Boolean viewOnly, Long departmentId) { }

    /** New details for an existing account. batch only applies to students; blank clears it. */
    public record AccountEdit(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 190) String email,
                              @Size(max = 40) String batch) { }

    public record MentorCreated(Long id, String name, String email, String temporaryPassword) { }

    /** One line of the HOD's mentor table. averageReadiness is 0 when the mentor has no mentees. */
    public record MentorSummary(Long id, String name, String email, Role role, int menteeCount,
                                String department, int averageReadiness, int gettingStartedCount,
                                Instant lastLoginAt, int minutesSpent, int loginCount) { }

    /** A student who signed up and waits for approval. */
    public record PendingStudent(Long id, String name, String email, String batch, String mentorName,
                                 Instant requestedAt) { }

    /** mentorId null removes the student's mentor. */
    public record AssignRequest(Long mentorId) { }

    /**
     * Many students at once. text has one student per line: name, email, batch (batch optional), separated by commas
     * or tabs, so a column pasted from Excel works. sendWelcome emails each new student their sign-in details.
     */
    public record BulkInput(@NotBlank @Size(max = 60000) String text, Long departmentId, Boolean sendWelcome) { }

    /** status is "created", "linked" (an existing student added to this mentor) or "failed" (message says why). */
    public record BulkRow(int line, String name, String email, String status, String temporaryPassword, String message) { }

    public record BulkResult(int created, int linked, int failed, int emailsQueued, java.util.List<BulkRow> rows) { }
}
