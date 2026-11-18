package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A multiple-choice question. The correct answer lives only on the server:
 * it is never sent to a student before they submit.
 */
@Entity
@Table(name = "questions", indexes = @Index(name = "idx_questions_topic", columnList = "topic_id"))
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    /** Stable id from the seed file (e.g. "c-pointers-i2") so re-seeding never duplicates a question. Null for legacy rows. */
    @Column(name = "question_key", unique = true, length = 60)
    private String key;

    /** Null for topics that are not split into levels (the soft-skills topics, for example). */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Difficulty difficulty;

    /** Chapter-style section inside the topic, e.g. "Pointers". Null when the topic has no sections. */
    @Column(length = 100)
    private String section;

    @Column(nullable = false, length = 1000)
    private String text;

    /** Optional code snippet shown above the options for "what is the output?" questions. */
    @Column(length = 2000)
    private String code;

    @ElementCollection
    @CollectionTable(name = "question_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "option_order")
    @Column(name = "option_text", nullable = false, length = 500)
    private List<String> options = new ArrayList<>();

    /** Zero-based index into {@link #options}. */
    @Column(nullable = false)
    private int correctIndex;

    @Column(length = 1000)
    private String explanation;

    @Column(nullable = false)
    private int sortOrder;

    /**
     * False once faculty remove the question. It is kept (not deleted) so the seeder, which re-adds seed
     * questions by key, never brings a removed question back.
     */
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean active = true;

    /** How many times students answered this question, and how many of those were right (for the accuracy column). */
    @Column(name = "times_answered", nullable = false, columnDefinition = "integer default 0")
    private int timesAnswered;

    @Column(name = "times_correct", nullable = false, columnDefinition = "integer default 0")
    private int timesCorrect;

    /** Set when a teacher marks the question as checked. Cleared whenever the question is edited. */
    @Column(name = "reviewed_at")
    private java.time.Instant reviewedAt;

    @Column(name = "reviewed_by", length = 120)
    private String reviewedBy;

    /** Called when the wording or answer changes, because old statistics no longer describe this question. */
    public void resetStats() { this.timesAnswered = 0; this.timesCorrect = 0; this.reviewedAt = null; this.reviewedBy = null; }
    public int getTimesAnswered() { return timesAnswered; }
    public int getTimesCorrect() { return timesCorrect; }
    public java.time.Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(java.time.Instant v) { this.reviewedAt = v; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String v) { this.reviewedBy = v; }
    public Long getId() { return id; }
    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
    public int getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(int correctIndex) { this.correctIndex = correctIndex; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
