package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A mentor (or the HOD) sends a friendly practice reminder to a student by email and, if the student agreed,
 * on WhatsApp. At most one reminder per student every 12 hours, so nobody can be spammed.
 */
@Service
public class NudgeService {

    public record NudgeResult(String email, String whatsapp) { }

    static final Duration GAP = Duration.ofHours(12);

    private final UserRepository users;
    private final Mailer mailer;
    private final WhatsAppSender whatsApp;
    private final AuditService audit;
    private final Map<Long, Instant> last = new ConcurrentHashMap<>();

    private final DepartmentScope scope;

    public NudgeService(UserRepository users, Mailer mailer, WhatsAppSender whatsApp, AuditService audit,
                        DepartmentScope scope) {
        this.scope = scope;
        this.users = users;
        this.mailer = mailer;
        this.whatsApp = whatsApp;
        this.audit = audit;
    }

    /** @param anyStudent true for the HOD, who may remind any student; a mentor may remind only their own mentees. */
    @Transactional(readOnly = true)
    public NudgeResult nudge(UserPrincipal me, Long studentId, boolean anyStudent) {
        User s = users.findById(studentId).orElse(null);
        if (s == null || s.getRole() != Role.STUDENT
                || (!anyStudent && (s.getMentor() == null || !s.getMentor().getId().equals(me.id())))
                || (anyStudent && !scope.sees(me, s))) {
            throw ApiException.notFound("That student is not your mentee.");
        }
        Instant now = Instant.now();
        Instant prev = last.get(s.getId());
        if (prev != null && now.isBefore(prev.plus(GAP))) {
            throw ApiException.tooManyRequests("This student was reminded recently. Try again later.");
        }
        last.put(s.getId(), now);

        mailer.send(s.getEmail(), "A reminder from your JMIT mentor",
                "Hello " + s.getName() + ",\n\nYour mentor has asked you to continue your placement practice. "
                        + "A short quiz today keeps you moving.\n\nOpen the JMIT Pre-Placement app and try a topic.");
        String wa = "not-opted-in";
        if (s.isWhatsappOptIn() && s.getPhone() != null) {
            wa = switch (whatsApp.send(s.getPhone(), s.getName())) {
                case SENT -> "sent";
                case FAILED -> "failed";
                case NOT_CONFIGURED -> "not-configured";
            };
        }
        audit.record("mentee.nudge", s.getEmail(), "Reminder by " + me.email() + ", WhatsApp: " + wa);
        return new NudgeResult("requested", wa);
    }
}
