package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** One graded quiz attempt by one student on one topic. History is kept; the latest attempt drives the scores. */
@Entity
@Table(name = "attempts", indexes = @Index(name = "idx_attempts_user_topic", columnList = "user_id, topic_id"))
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false)
    private int total;

    /** Chosen option per question in quiz order, e.g. "1,0,3,-1" (-1 means skipped). Useful for later analytics. */
    @Column(nullable = false, length = 500)
    private String answers;

    @Column(nullable = false)
    private Instant takenAt = Instant.now();

    /** The level tested, or null for topics without levels. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Difficulty difficulty;

    /** Set for section practice; null for full level tests. */
    @Column(length = 100)
    private String section;

    /**
     * Only scored attempts change the student's readiness numbers. Section practice is saved
     * (so the history is complete) but not scored, because a 3-question quiz is too small to trust.
     */
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean scored = true;

    /** Score as a whole-number percentage. */
    public int percent() {
        return total == 0 ? 0 : (int) Math.round(100.0 * score / total);
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public String getAnswers() { return answers; }
    public void setAnswers(String answers) { this.answers = answers; }
    public Instant getTakenAt() { return takenAt; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public boolean isScored() { return scored; }
    public void setScored(boolean scored) { this.scored = scored; }
}
