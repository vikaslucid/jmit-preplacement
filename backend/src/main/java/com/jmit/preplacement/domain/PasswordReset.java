package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** A one-time "forgot password" link. Only a hash of the token is stored, so a database leak cannot be used to reset accounts. */
@Entity
@Table(name = "password_resets", indexes = @Index(name = "idx_reset_hash", columnList = "tokenHash", unique = true))
public class PasswordReset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant usedAt;

    protected PasswordReset() { }

    public PasswordReset(User user, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    public User getUser() { return user; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }
    public void setUsedAt(Instant usedAt) { this.usedAt = usedAt; }
}
