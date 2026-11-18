package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * One timed mock test. The server writes startedAt when the test is handed out and decides on submission whether the
 * time was kept, so a student cannot gain time by pausing the browser clock. Single use: submittedAt is set once.
 */
@Entity
@Table(name = "mock_sessions", indexes = @Index(name = "idx_mock_user", columnList = "user_id"))
public class MockSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    /** BEGINNER / INTERMEDIATE / ADVANCED, or null for topics that are not split into levels. */
    @Column(length = 20)
    private String level;

    /** The questions handed out, e.g. "12,40,7". Answers to any other question are refused. */
    @Column(nullable = false, length = 400)
    private String questionIds;

    @Column(nullable = false)
    private int limitSeconds;

    @Column(nullable = false)
    private Instant startedAt = Instant.now();

    private Instant submittedAt;

    /** The graded attempt this session produced (null until submitted). */
    private Long attemptId;

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getQuestionIds() { return questionIds; }
    public void setQuestionIds(String questionIds) { this.questionIds = questionIds; }
    public int getLimitSeconds() { return limitSeconds; }
    public void setLimitSeconds(int limitSeconds) { this.limitSeconds = limitSeconds; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public Long getAttemptId() { return attemptId; }
    public void setAttemptId(Long attemptId) { this.attemptId = attemptId; }
}
