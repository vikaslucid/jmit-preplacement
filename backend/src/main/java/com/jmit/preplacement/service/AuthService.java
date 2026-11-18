package com.jmit.preplacement.service;

import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.AuthDtos.*;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.JwtService;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Registration (students only), account creation for mentors and the HOD, login and password change. */
@Service
public class AuthService {

    private final org.springframework.transaction.support.TransactionTemplate tx;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginAttemptService attempts;
    private final AuditService audit;
    private final List<String> allowedDomains;
    /** Compared against when the email is unknown, so a missing account and a wrong password take similar time. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, AppProperties props,
                       LoginAttemptService attempts, AuditService audit,
                       org.springframework.transaction.PlatformTransactionManager txManager) {
        this.tx = new org.springframework.transaction.support.TransactionTemplate(txManager);
        this.attempts = attempts;
        this.audit = audit;
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.allowedDomains = props.registration().allowedEmailDomains().stream()
                .map(d -> d.trim().toLowerCase(Locale.ROOT)).filter(d -> !d.isEmpty()).toList();
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    public static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Creates an account. Students cannot sign up themselves. Used by mentors adding a new mentee, and by the HOD creating a mentor.
     * enforceDomain applies the college-email rule (students only; staff may use any address).
     */
    @Transactional
    public User createUser(String name, String rawEmail, String rawPassword, Role role, String batch,
                           boolean enforceDomain) {
        String email = normalise(rawEmail);
        if (enforceDomain && !allowedDomains.isEmpty()) {
            String domain = email.substring(email.indexOf('@') + 1);
            if (!allowedDomains.contains(domain)) {
                throw ApiException.badRequest("Please use a college email address.");
            }
        }
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        User user = new User();
        user.setName(name.trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(rawPassword));
        user.setRole(role);
        user.setBatch(batch == null || batch.isBlank() ? null : batch.trim());
        return users.save(user);
    }

    /** A random password that is easy to read out loud (no 0/O or 1/l/I). Shown once to whoever creates the account. */
    public static String temporaryPassword() {
        String alphabet = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        java.security.SecureRandom rnd = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    @Transactional
    public void changePassword(UserPrincipal p, ChangePasswordRequest req) {
        User u = users.findById(p.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        if (!encoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw ApiException.badRequest("Your current password is not correct.");
        }
        u.setPasswordHash(encoder.encode(req.newPassword()));
        u.setMustChangePassword(false);
        audit.record("password.change", u.getEmail(), null);
    }

    /** Gives a still-valid login a fresh token, so people who are actively using the app are not logged out mid-study. */
    @Transactional(readOnly = true)
    public AuthResponse refresh(UserPrincipal p) {
        return respond(users.findById(p.id()).orElseThrow(() -> ApiException.notFound("User not found")));
    }

    /** Sets a new password directly (used when staff issue a temporary one). */
    public void setPassword(User u, String rawPassword) {
        u.setPasswordHash(encoder.encode(rawPassword));
        u.setMustChangePassword(true);          // a password handed over by staff must be replaced at first login
        attempts.succeeded(u.getEmail());
    }

    @Transactional
    public void acceptConsent(UserPrincipal p) {
        User u = users.findById(p.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.getConsentAt() == null) {
            u.setConsentAt(java.time.Instant.now());
        }
    }

    /**
     * Password hashing is deliberately slow (about 0.1 s of one CPU core). Without a limit, a crowd logging in at once
     * ties up every core and every database connection, and quiz traffic stalls behind it. So at most one hash per
     * core runs at a time, the rest wait their turn holding nothing, and the database work is done afterwards.
     */
    private final java.util.concurrent.Semaphore hashing =
            new java.util.concurrent.Semaphore(Math.max(1, Runtime.getRuntime().availableProcessors()), true);

    public AuthResponse login(LoginRequest req) {
        String key = normalise(req.email());
        java.time.Instant now = java.time.Instant.now();
        attempts.checkAllowed(key, now);

        // 1. read the stored hash (short transaction), 2. check the password (no connection held), 3. record the result
        String storedHash = tx.execute(s -> users.findByEmail(key).map(User::getPasswordHash).orElse(null));
        boolean known = storedHash != null;
        boolean ok = verify(req.password(), known ? storedHash : dummyHash) && known;

        // A wrong password must still save the audit line, so failures are committed, then reported.
        java.util.concurrent.atomic.AtomicReference<RuntimeException> failure = new java.util.concurrent.atomic.AtomicReference<>();
        AuthResponse response = tx.execute(s -> {
            if (!ok) {
                if (attempts.failed(key, now)) {
                    audit.record("login.locked", key, "Locked for 15 minutes after repeated wrong passwords");
                }
                failure.set(new BadCredentialsException("Invalid email or password"));
                return null;
            }
            User user = users.findByEmail(key).orElse(null);
            if (user == null) {
                failure.set(new BadCredentialsException("Invalid email or password"));
                return null;
            }
            if (!user.isApproved()) {
                failure.set(ApiException.forbidden("Your account is waiting for approval by your mentor, the HOD or the Admin."));
                return null;
            }
            attempts.succeeded(key);
            ActivityService.recordLogin(user, java.time.Instant.now());
            return respond(user);
        });
        if (failure.get() != null) {
            throw failure.get();
        }
        return response;
    }

    private boolean verify(String raw, String hash) {
        try {
            if (!hashing.tryAcquire(20, java.util.concurrent.TimeUnit.SECONDS)) {
                throw ApiException.tooManyRequests("The server is busy. Please try again in a moment.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.tooManyRequests("The server is busy. Please try again in a moment.");
        }
        try {
            return encoder.matches(raw, hash);
        } finally {
            hashing.release();
        }
    }

    @Transactional(readOnly = true)
    public UserInfo me(UserPrincipal p) {
        User u = users.findById(p.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        return info(u);
    }

    private AuthResponse respond(User u) {
        return new AuthResponse(jwt.generate(u), info(u));
    }

    private static UserInfo info(User u) {
        return new UserInfo(u.getId(), u.getName(), u.getEmail(), u.effectiveRole(), u.getBatch(),
                u.getMentor() == null ? null : u.getMentor().getName(),
                u.getRole() == Role.STUDENT && u.getConsentAt() == null, u.isMustChangePassword(),
                u.getDepartment() == null ? null : u.getDepartment().getName());
    }
}
