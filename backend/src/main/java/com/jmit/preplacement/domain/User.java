package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** A student or faculty member. Table is "users" because "user" is reserved in several databases. */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Always stored lower-case. */
    @Column(nullable = false, length = 190)
    private String email;

    /** BCrypt hash. The real password is never stored. */
    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** WhatsApp number as digits with country code (for example 919876543210). Optional. */
    @Column(length = 20)
    private String phone;

    /** True only if the person agreed to receive reminders on WhatsApp. Reminders are never sent without it. */
    @Column(name = "whatsapp_opt_in", nullable = false, columnDefinition = "boolean default false")
    private boolean whatsappOptIn;

    /** Optional group label such as "BCA-2023", used for filtering in the faculty view. */
    @Column(length = 40)
    private String batch;

    /** When this person accepted the privacy notice. Null for a student a mentor created who has not logged in yet. */
    @Column(name = "consent_at")
    private Instant consentAt;

    /** When this person last logged in (or registered). Null for accounts that have not logged in since tracking began. */
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    /** The last time the open app reported activity (a heartbeat while the person was using it). */
    @Column(name = "last_active_at")
    private Instant lastActiveAt;

    @Column(name = "login_count", nullable = false, columnDefinition = "integer default 0")
    private int loginCount = 0;

    /** Seconds spent actively using the app, added up from heartbeats. See ActivityService for the rules. */
    @Column(name = "active_seconds", nullable = false, columnDefinition = "bigint default 0")
    private long activeSeconds = 0;

    /** True for the head of department. The HOD is a FACULTY (mentor) row with this flag set. */
    @Column(name = "is_head", nullable = false, columnDefinition = "boolean default false")
    private boolean head = false;

    /** For a student: the mentor (FACULTY or HOD) who looks after them. Null means not assigned yet. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mentor_id")
    private User mentor;

    /** A read-only account (the real head of department). Only meaningful together with role FACULTY. */
    @Column(name = "is_viewer", nullable = false, columnDefinition = "boolean default false")
    private boolean viewer = false;

    /**
     * False while a student who signed up by themselves waits for a mentor, the HOD or the Admin to approve them.
     * Existing accounts and accounts made by staff are approved. A pending student cannot log in or be seen in lists.
     */
    @Column(name = "is_approved", nullable = false, columnDefinition = "boolean default true")
    private boolean approved = true;

    /** When this person last opened the placement notice board; notices newer than this show as "new". */
    @Column(name = "notices_seen_at")
    private Instant noticesSeenAt;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getBatch() { return batch; }
    public void setBatch(String batch) { this.batch = batch; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isWhatsappOptIn() { return whatsappOptIn; }
    public void setWhatsappOptIn(boolean v) { this.whatsappOptIn = v; }
    public Instant getConsentAt() { return consentAt; }
    public void setConsentAt(Instant v) { this.consentAt = v; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant v) { this.lastLoginAt = v; }
    public Instant getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(Instant v) { this.lastActiveAt = v; }
    public int getLoginCount() { return loginCount; }
    public void setLoginCount(int v) { this.loginCount = v; }
    public long getActiveSeconds() { return activeSeconds; }
    public void setActiveSeconds(long v) { this.activeSeconds = v; }
    public boolean isHead() { return head; }
    public void setHead(boolean head) { this.head = head; }
    /** The role the rest of the app sees: HOD for the head, otherwise the stored role. */
    public Role effectiveRole() {
        if (role == Role.FACULTY && head) return Role.HOD;
        if (role == Role.FACULTY && viewer) return Role.VIEWER;
        return role;
    }
    /** The department this person belongs to. Null only for the Admin (college level), who sees every department. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Long departmentId() { return department == null ? null : department.getId(); }

    /** True while the person still uses a temporary password someone else created for them; cleared when they choose their own. */
    @Column(name = "must_change_password", nullable = false, columnDefinition = "boolean default false")
    private boolean mustChangePassword = false;

    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean v) { this.mustChangePassword = v; }

    public boolean isViewer() { return viewer; }
    public void setViewer(boolean viewer) { this.viewer = viewer; }
    public User getMentor() { return mentor; }
    public void setMentor(User mentor) { this.mentor = mentor; }
    public Instant getNoticesSeenAt() { return noticesSeenAt; }
    public void setNoticesSeenAt(Instant v) { this.noticesSeenAt = v; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public Instant getCreatedAt() { return createdAt; }
}
