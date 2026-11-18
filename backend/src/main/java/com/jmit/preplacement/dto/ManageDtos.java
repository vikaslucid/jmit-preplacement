package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request and response shapes for the faculty question-management screen. */
public final class ManageDtos {
    private ManageDtos() { }

    /** A question as faculty see it: the answer and explanation are included. */
    public record QuestionAdminView(Long id, String key, Long topicId, Difficulty level, String section,
                                    String text, String code, List<String> options, int correctIndex,
                                    String explanation, int timesAnswered, int timesCorrect,
                                    java.time.Instant reviewedAt, String reviewedBy, int reports) { }

    public record ReviewedInput(boolean reviewed) { }

    /** The full handout of a topic, in simple markdown. */
    public record HandoutInput(@jakarta.validation.constraints.Size(max = 30000) String handout) { }

    /** What faculty send to add or change a question. */
    public record QuestionInput(
            @NotNull Long topicId,
            Difficulty level,
            @Size(max = 100) String section,
            @NotBlank @Size(max = 1000) String text,
            @Size(max = 2000) String code,
            @NotNull @Size(min = 2, max = 6) List<@NotBlank @Size(max = 500) String> options,
            @NotNull Integer correctIndex,
            @Size(max = 1000) String explanation) { }
}
