package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A private note a mentor keeps about a student, with an optional follow-up date.
 * Students never see notes. The mentor who owns the student and the admin can.
 */
@Entity
@Table(name = "mentor_notes", indexes = @Index(name = "idx_note_student", columnList = "student_id"))
public class MentorNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(nullable = false, length = 1000)
    private String text;

    /** Optional date by which the mentor wants to check back with the student. */
    @Column(name = "follow_up_on")
    private LocalDate followUpOn;

    @Column(nullable = false)
    private boolean done;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected MentorNote() { }

    public MentorNote(User student, User author, String text, LocalDate followUpOn) {
        this.student = student;
        this.author = author;
        this.text = text;
        this.followUpOn = followUpOn;
    }

    public Long getId() { return id; }
    public User getStudent() { return student; }
    public User getAuthor() { return author; }
    public String getText() { return text; }
    public LocalDate getFollowUpOn() { return followUpOn; }
    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }
    public Instant getCreatedAt() { return createdAt; }
}
