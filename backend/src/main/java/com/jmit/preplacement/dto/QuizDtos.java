package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Difficulty;
import com.jmit.preplacement.domain.Track;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** Topics, quizzes and graded results. Note that QuestionView has no correct answer by design. */
public final class QuizDtos {
    private QuizDtos() { }

    public record TopicSummary(Long id, String code, String name, Track track, String blurb,
                               int questionCount, Integer latestPercent, boolean examPrep) { }

    /** One practice level: how many questions it has and the student's latest scored result (null = not tried). */
    public record LevelInfo(Difficulty level, int questionCount, Integer latestPercent) { }

    /** A chapter-style section of a topic, e.g. "Pointers". */
    public record SectionInfo(String name, int questionCount) { }

    /** levels and sections are empty for topics that are not split up. */
    public record TopicDetail(Long id, String code, String name, Track track, String blurb,
                              List<String> notes, String handout, int questionCount,
                              Integer latestPercent, List<LevelInfo> levels, List<SectionInfo> sections,
                              boolean examPrep) { }

    /** A question as a student sees it before answering: no correct index, no explanation. */
    public record QuestionView(Long id, String text, String code, String section, Difficulty level,
                               List<String> options) { }

    /** scored=true means finishing this quiz will update the student's readiness numbers. */
    public record QuizResponse(Long topicId, String topicName, Difficulty level, String section, boolean scored,
                               List<QuestionView> questions) { }

    public record AnswerDto(@NotNull Long questionId, @NotNull Integer selectedIndex) { }

    /** level and section tell the server which kind of quiz this was; both are checked against the questions. */
    public record SubmitRequest(@NotEmpty @Size(max = 100) List<@Valid AnswerDto> answers,
                                String level, @Size(max = 100) String section) { }

    /** A question as it appears in the result, after submitting. correctIndex and explanation are null when the key is hidden. */
    public record QuestionReview(Long questionId, String text, String code, List<String> options, Integer selectedIndex,
                                 Integer correctIndex, boolean correct, String explanation) { }

    public record AttemptResult(Long attemptId, Long topicId, String topicName, int score, int total,
                                int percent, Instant takenAt, Difficulty level, String section, boolean scored,
                                List<QuestionReview> review) { }
}
