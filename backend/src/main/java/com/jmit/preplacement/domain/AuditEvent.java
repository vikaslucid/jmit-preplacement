package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** One line of the audit trail: who did what to what, and when. Never edited or deleted by the app. */
@Entity
@Table(name = "audit_events", indexes = @Index(name = "idx_audit_at", columnList = "at"))
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant at = Instant.now();

    /** Null when the action was not done by a signed-in person (for example a login lockout). */
    private Long actorId;

    @Column(length = 190)
    private String actorEmail;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 190)
    private String target;

    @Column(length = 500)
    private String details;

    protected AuditEvent() { }

    public AuditEvent(Long actorId, String actorEmail, String action, String target, String details) {
        this.actorId = actorId;
        this.actorEmail = actorEmail;
        this.action = action;
        this.target = target;
        this.details = details == null || details.length() <= 500 ? details : details.substring(0, 500);
    }

    public Long getId() { return id; }
    public Instant getAt() { return at; }
    public Long getActorId() { return actorId; }
    public String getActorEmail() { return actorEmail; }
    public String getAction() { return action; }
    public String getTarget() { return target; }
    public String getDetails() { return details; }
}
