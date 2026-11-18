package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** A programming exercise: statement plus test cases (see {@link CodingTestCase}). Department null = shared by all. */
@Entity
@Table(name = "coding_problems")
public class CodingProblem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    /** Problem text in simple markdown, including input and output format. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String statement;

    /** EASY, MEDIUM or HARD. */
    @Column(nullable = false, length = 10)
    private String difficulty = "EASY";

    /** Short topic label such as "Loops" or "Strings". */
    @Column(length = 60)
    private String tag;

    @Column(nullable = false)
    private int timeLimitSeconds = 2;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long departmentId() { return department == null ? null : department.getId(); }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatement() { return statement; }
    public void setStatement(String statement) { this.statement = statement; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public int getTimeLimitSeconds() { return timeLimitSeconds; }
    public void setTimeLimitSeconds(int timeLimitSeconds) { this.timeLimitSeconds = timeLimitSeconds; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Instant getCreatedAt() { return createdAt; }
}
