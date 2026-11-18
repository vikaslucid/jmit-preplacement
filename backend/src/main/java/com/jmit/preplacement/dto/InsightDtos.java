package com.jmit.preplacement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Shapes for mentor notes, progress over time and the student detail page. */
public final class InsightDtos {
    private InsightDtos() { }

    public record NoteInput(@NotBlank @Size(max = 1000) String text, LocalDate followUpOn) { }

    public record DoneInput(boolean done) { }

    public record NoteView(Long id, String text, LocalDate followUpOn, boolean done, Instant createdAt,
                           String authorName, boolean mine) { }

    /** One finished quiz, for the score history. */
    public record AttemptPoint(String topic, String level, String section, int percent, int score, int total,
                               boolean scored, Instant takenAt) { }

    public record DayMinutes(LocalDate day, int minutes) { }

    public record ProgressView(List<AttemptPoint> attempts, List<DayMinutes> days) { }

    public record StudentDetail(Long id, String name, String email, String batch, String mentorName,
                                Instant lastLoginAt, Instant lastActiveAt, int minutesSpent, int loginCount,
                                Integer inactiveDays, ProgressView progress, List<NoteView> notes) { }

    public record DueFollowUp(Long noteId, Long studentId, String studentName, String text, LocalDate followUpOn) { }
}
