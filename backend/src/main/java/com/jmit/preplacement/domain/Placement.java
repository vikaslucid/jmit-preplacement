package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** One job offer received by a student. A student can have several. Recorded by staff; the student can read their own. */
@Entity
@Table(name = "placements", indexes = @Index(name = "idx_placement_student", columnList = "student_id"))
public class Placement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    /** Who recorded it. Becomes empty if that staff account is later removed; the offer itself stays. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by_id")
    private User recordedBy;

    @Column(nullable = false, length = 120)
    private String company;

    @Column(name = "job_role", length = 120)
    private String jobRole;

    /** Annual package in lakhs per annum (LPA). Optional: some offers are recorded before the figure is known. */
    @Column(name = "package_lpa", precision = 7, scale = 2)
    private BigDecimal packageLpa;

    @Column(name = "offered_on", nullable = false)
    private LocalDate offeredOn;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Placement() { }

    public Placement(User student, User recordedBy, String company, String jobRole, BigDecimal packageLpa, LocalDate offeredOn) {
        this.student = student;
        this.recordedBy = recordedBy;
        this.company = company;
        this.jobRole = jobRole;
        this.packageLpa = packageLpa;
        this.offeredOn = offeredOn;
    }

    public Long getId() { return id; }
    public User getStudent() { return student; }
    public User getRecordedBy() { return recordedBy; }
    public String getCompany() { return company; }
    public String getJobRole() { return jobRole; }
    public BigDecimal getPackageLpa() { return packageLpa; }
    public LocalDate getOfferedOn() { return offeredOn; }
    public Instant getCreatedAt() { return createdAt; }
}
