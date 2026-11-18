package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** One graded submission by a student. History is kept; "solved" means at least one ACCEPTED submission. */
@Entity
@Table(name = "coding_submissions", indexes = @Index(name = "idx_csub_user_problem", columnList = "user_id, problem_id"))
public class CodingSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id")
    private CodingProblem problem;

    @Column(nullable = false, length = 10)
    private String language;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String code;

    /** ACCEPTED, WRONG_ANSWER, TIME_LIMIT, RUNTIME_ERROR or COMPILE_ERROR. */
    @Column(nullable = false, length = 20)
    private String verdict;

    @Column(nullable = false)
    private int passed;

    @Column(nullable = false)
    private int total;

    @Column(nullable = false)
    private int maxMs;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public CodingProblem getProblem() { return problem; }
    public void setProblem(CodingProblem problem) { this.problem = problem; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getVerdict() { return verdict; }
    public void setVerdict(String verdict) { this.verdict = verdict; }
    public int getPassed() { return passed; }
    public void setPassed(int passed) { this.passed = passed; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public int getMaxMs() { return maxMs; }
    public void setMaxMs(int maxMs) { this.maxMs = maxMs; }
    public Instant getCreatedAt() { return createdAt; }
}
