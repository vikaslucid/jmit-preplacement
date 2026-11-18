package com.jmit.preplacement.service;

import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.domain.PasswordReset;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.PasswordResetRepository;
import com.jmit.preplacement.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * "Forgot password" by email. The request always looks the same whether or not the email has an account,
 * so it cannot be used to find out who is registered. Links last 30 minutes, work once, and at most three
 * can be requested per hour for one account.
 */
@Service
public class PasswordResetService {

    static final Duration LIFETIME = Duration.ofMinutes(30);

    private final UserRepository users;
    private final PasswordResetRepository resets;
    private final PasswordEncoder encoder;
    private final Mailer mailer;
    private final AppProperties props;
    private final LoginAttemptService attempts;
    private final AuditService audit;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository users, PasswordResetRepository resets, PasswordEncoder encoder,
                                Mailer mailer, AppProperties props, LoginAttemptService attempts, AuditService audit) {
        this.users = users;
        this.resets = resets;
        this.encoder = encoder;
        this.mailer = mailer;
        this.props = props;
        this.attempts = attempts;
        this.audit = audit;
    }

    @Transactional
    public void request(String rawEmail) {
        User u = users.findByEmail(AuthService.normalise(rawEmail)).orElse(null);
        if (u == null) {
            return;
        }
        Instant now = Instant.now();
        if (resets.countRecent(u.getId(), now.minus(Duration.ofHours(1))) >= 3) {
            return;
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        resets.save(new PasswordReset(u, hash(token), now.plus(LIFETIME)));
        String base = props.mail().publicUrl() == null ? "" : props.mail().publicUrl().replaceAll("/+$", "");
        mailer.send(u.getEmail(), "Reset your JMIT Pre-Placement password",
                "Hello " + u.getName() + ",\n\nUse this link within 30 minutes to choose a new password:\n"
                        + base + "/#/reset?token=" + token
                        + "\n\nIf you did not ask for this, you can ignore this email.");
    }

    @Transactional
    public void complete(String token, String newPassword) {
        PasswordReset r = resets.findByTokenHash(hash(token == null ? "" : token)).orElse(null);
        Instant now = Instant.now();
        if (r == null || r.getUsedAt() != null || now.isAfter(r.getExpiresAt())) {
            throw ApiException.badRequest("This reset link is invalid or has expired. Request a new one.");
        }
        User u = r.getUser();
        u.setPasswordHash(encoder.encode(newPassword));
        u.setMustChangePassword(false);
        r.setUsedAt(now);
        attempts.succeeded(u.getEmail());
        audit.record("password.reset-by-email", u.getEmail(), null);
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
