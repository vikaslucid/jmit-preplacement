package com.jmit.preplacement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Request and response shapes for the placement notice board. */
public final class NoticeDtos {
    private NoticeDtos() { }

    /**
     * What the Admin or HOD fills in. applyLink must be an http or https address: anything else (for example
     * "javascript:...") is refused, because the link is shown to every student as a clickable address.
     * emailStudents is only used when creating: it also emails the students who may see the notice.
     */
    public record NoticeInput(
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 100) String company,
            @Size(max = 100) String roleTitle,
            @NotBlank @Size(max = 4000) String details,
            @Size(max = 500) String eligibility,
            LocalDate driveDate,
            LocalDate lastDate,
            @Size(max = 300) @Pattern(regexp = "^$|^https?://\\S+$", message = "Use a full web address starting with http:// or https://") String applyLink,
            @Size(max = 40) String targetBatch,
            Boolean pinned,
            Boolean emailStudents,
            Long departmentId) { }

    public record NoticeView(Long id, String title, String company, String roleTitle, String details,
                             String eligibility, LocalDate driveDate, LocalDate lastDate, String applyLink,
                             String targetBatch, boolean pinned, boolean closed, boolean deadlinePassed,
                             String postedBy, Instant createdAt, boolean isNew, String department) { }

    /** newCount: notices posted since this person last opened the board. */
    public record NoticeBoard(List<NoticeView> notices, int newCount) { }

    public record NewCount(int newCount) { }

    /** emailed is how many students were queued for an email (0 when not asked for). */
    public record NoticeCreated(NoticeView notice, int emailed) { }
}
