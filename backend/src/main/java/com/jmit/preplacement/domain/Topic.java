package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.util.Arrays;
import java.util.List;

/** A practice area such as "SQL & DBMS" or "Communication". Holds the handout notes. */
@Entity
@Table(name = "topics", uniqueConstraints = @UniqueConstraint(name = "uk_topics_code", columnNames = "code"))
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Short stable key, e.g. "sql". Used by the seed file and the front end. */
    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Track track;

    @Column(length = 300)
    private String blurb;

    /** Handout notes, one per line. */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /** Full handout in simple markdown. Teachers edit it in the app; the seed only fills it while it is empty. */
    @Column(columnDefinition = "TEXT")
    private String handout;

    @Column(nullable = false)
    private int sortOrder;

    /**
     * True for exam-preparation topics (GATE, banking, government exams). They are practised like any other topic
     * but are left out of the placement readiness score, the weakest-topic suggestion and the department averages.
     */
    @Column(name = "exam_prep", nullable = false, columnDefinition = "boolean default false")
    private boolean examPrep;

    /** The one department this topic is for. Null means it is shared by every department. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Long departmentId() { return department == null ? null : department.getId(); }
    /** True when a person in the department with this id may practise or manage the topic (a shared topic is visible to all). */
    public boolean visibleTo(Long departmentId) { return department == null || department.getId().equals(departmentId); }

    public List<String> noteList() {
        return notes == null || notes.isBlank() ? List.of() : Arrays.asList(notes.split("\n"));
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Track getTrack() { return track; }
    public void setTrack(Track track) { this.track = track; }
    public String getBlurb() { return blurb; }
    public void setBlurb(String blurb) { this.blurb = blurb; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getHandout() { return handout; }
    public void setHandout(String handout) { this.handout = handout; }
    public boolean isExamPrep() { return examPrep; }
    public void setExamPrep(boolean examPrep) { this.examPrep = examPrep; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
