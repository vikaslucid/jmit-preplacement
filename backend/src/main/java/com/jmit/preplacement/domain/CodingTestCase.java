package com.jmit.preplacement.domain;

import jakarta.persistence.*;

/** One input/expected-output pair. Sample cases are shown to students; hidden cases only report pass or fail. */
@Entity
@Table(name = "coding_test_cases", indexes = @Index(name = "idx_ctc_problem", columnList = "problem_id"))
public class CodingTestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id")
    private CodingProblem problem;

    @Column(name = "case_input", nullable = false, columnDefinition = "TEXT")
    private String input;

    @Column(name = "case_expected", nullable = false, columnDefinition = "TEXT")
    private String expected;

    @Column(nullable = false)
    private boolean hidden;

    @Column(nullable = false)
    private int position;

    public Long getId() { return id; }
    public CodingProblem getProblem() { return problem; }
    public void setProblem(CodingProblem problem) { this.problem = problem; }
    public String getInput() { return input; }
    public void setInput(String input) { this.input = input; }
    public String getExpected() { return expected; }
    public void setExpected(String expected) { this.expected = expected; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
