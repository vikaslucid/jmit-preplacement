package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A student's "this question looks wrong" report. One report per student per question, so a single student
 * cannot inflate the count. Teachers see the count next to the question and use it to decide what to re-check.
 */
@Entity
@Table(name = "question_reports",
        uniqueConstraints = @UniqueConstraint(name = "uk_report_question_user", columnNames = {"question_id", "user_id"}),
        indexes = @Index(name = "idx_report_question", columnList = "question_id"))
public class QuestionReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected QuestionReport() { }

    public QuestionReport(Long questionId, Long userId) {
        this.questionId = questionId;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public Long getQuestionId() { return questionId; }
    public Long getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
}
