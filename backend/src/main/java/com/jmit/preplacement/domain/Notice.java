package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

/**
 * One placement notice: a company is coming to hire, or an opportunity students should know about.
 * The Admin and HOD post them; everyone logged in reads them. When targetBatch is set, only students of that
 * batch (and all staff) see the notice.
 */
@Entity
@Table(name = "notices", indexes = @Index(name = "idx_notice_created", columnList = "created_at"))
public class Notice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 100)
    private String company;

    /** The job role on offer, e.g. "Junior Java Developer". Optional. */
    @Column(name = "role_title", length = 100)
    private String roleTitle;

    @Column(nullable = false, length = 4000)
    private String details;

    /** Who may apply, in words: "BCA 2024-27, 60% throughout, no backlogs". Optional. */
    @Column(length = 500)
    private String eligibility;

    @Column(name = "drive_date")
    private LocalDate driveDate;

    /** Apply by this date. After it the notice is shown as "deadline passed". */
    @Column(name = "last_date")
    private LocalDate lastDate;

    /** Optional web address to apply or read more. Only http and https addresses are stored. */
    @Column(name = "apply_link", length = 300)
    private String applyLink;

    /** Null means everyone; otherwise a batch label such as "BCA-2024", matched ignoring case. */
    @Column(name = "target_batch", length = 40)
    private String targetBatch;

    /** Null means every department; otherwise only students of that department see the notice. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean pinned;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean closed;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Notice() { }

    public Notice(User author) { this.author = author; }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getCompany() { return company; }
    public void setCompany(String v) { this.company = v; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String v) { this.roleTitle = v; }
    public String getDetails() { return details; }
    public void setDetails(String v) { this.details = v; }
    public String getEligibility() { return eligibility; }
    public void setEligibility(String v) { this.eligibility = v; }
    public LocalDate getDriveDate() { return driveDate; }
    public void setDriveDate(LocalDate v) { this.driveDate = v; }
    public LocalDate getLastDate() { return lastDate; }
    public void setLastDate(LocalDate v) { this.lastDate = v; }
    public String getApplyLink() { return applyLink; }
    public void setApplyLink(String v) { this.applyLink = v; }
    public String getTargetBatch() { return targetBatch; }
    public void setTargetBatch(String v) { this.targetBatch = v; }
    public boolean isPinned() { return pinned; }
    public void setPinned(boolean v) { this.pinned = v; }
    public boolean isClosed() { return closed; }
    public void setClosed(boolean v) { this.closed = v; }
    public User getAuthor() { return author; }
    public Instant getCreatedAt() { return createdAt; }
}
