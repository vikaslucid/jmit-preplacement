package com.jmit.preplacement.service;

import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.dto.MentorDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Adds many students for one mentor in a single step (a pasted list of "name, email, batch" lines).
 *
 * <p>This class is deliberately not transactional: every line goes through {@link MentorService#addMentee}, which is
 * its own transaction. One bad line (a duplicate email, a wrong domain) therefore fails alone and the other lines
 * still succeed. Welcome emails are queued on one background worker after the accounts exist, so a slow mail server
 * never holds up the screen and the daily email limit of a free plan is respected by a short pause between mails.
 */
@Service
public class BulkEnrolService {

    private static final Logger log = LoggerFactory.getLogger(BulkEnrolService.class);
    static final int MAX_ROWS = 300;

    private final MentorService mentors;
    private final Mailer mailer;
    private final String publicUrl;
    private final long pauseMillis;
    private final ExecutorService mailQueue = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "welcome-mail");
        t.setDaemon(true);
        return t;
    });

    public BulkEnrolService(MentorService mentors, Mailer mailer, AppProperties props,
                            @Value("${app.notices.mail-pause-ms:200}") long pauseMillis) {
        this.mentors = mentors;
        this.mailer = mailer;
        this.pauseMillis = Math.max(0, pauseMillis);
        this.publicUrl = props.mail().publicUrl() == null ? "" : props.mail().publicUrl().replaceAll("/+$", "");
    }

    public BulkResult enrol(UserPrincipal me, BulkInput in) {
        List<String[]> lines = parse(in.text());
        if (lines.isEmpty()) throw ApiException.badRequest("Paste at least one line: name, email, batch.");
        if (lines.size() > MAX_ROWS) throw ApiException.badRequest("Add at most " + MAX_ROWS + " students at a time.");

        List<BulkRow> rows = new ArrayList<>();
        List<String[]> welcome = new ArrayList<>();       // {name, email, temporary password}
        int created = 0, linked = 0, failed = 0;
        int lineNo = 0;
        for (String[] f : lines) {
            lineNo++;
            String name = f[0], email = f[1], batch = f[2];
            try {
                MenteeResult r = mentors.addMentee(me, new MenteeInput(email, name, batch, in.departmentId()));
                if (r.created()) {
                    created++;
                    rows.add(new BulkRow(lineNo, name, email, "created", r.temporaryPassword(), null));
                    welcome.add(new String[]{r.name(), r.email(), r.temporaryPassword()});
                } else {
                    linked++;
                    rows.add(new BulkRow(lineNo, name, email, "linked", null, "Already had an account; now your mentee."));
                }
            } catch (ApiException e) {
                failed++;
                rows.add(new BulkRow(lineNo, name, email, "failed", null, e.getMessage()));
            } catch (RuntimeException e) {
                failed++;
                log.warn("Bulk add failed for line {}: {}", lineNo, e.toString());
                rows.add(new BulkRow(lineNo, name, email, "failed", null, "Could not add this student."));
            }
        }
        int queued = Boolean.TRUE.equals(in.sendWelcome()) ? queueWelcome(me.name(), welcome) : 0;
        return new BulkResult(created, linked, failed, queued, rows);
    }

    /** One student per line; commas or tabs; a first line that starts with "name" is a header and is skipped. */
    static List<String[]> parse(String text) {
        List<String[]> out = new ArrayList<>();
        boolean first = true;
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("[,\\t;]", -1);
            String name = parts.length > 0 ? parts[0].trim() : "";
            String email = parts.length > 1 ? parts[1].trim() : "";
            String batch = parts.length > 2 ? parts[2].trim() : "";
            if (first && name.equalsIgnoreCase("name")) { first = false; continue; }
            first = false;
            out.add(new String[]{name, email, batch});
        }
        return out;
    }

    private int queueWelcome(String mentorName, List<String[]> people) {
        if (people.isEmpty()) return 0;
        List<String[]> copy = List.copyOf(people);
        mailQueue.submit(() -> {
            for (String[] p : copy) {
                try {
                    mailer.send(p[1], "Your JMIT Pre-Placement account",
                            "Hello " + p[0] + ",\n\n" + mentorName + " has created your account on the JMIT Pre-Placement app, "
                                    + "where you practise for placements.\n\n"
                                    + (publicUrl.isEmpty() ? "" : "Open: " + publicUrl + "\n")
                                    + "Email: " + p[1] + "\nTemporary password: " + p[2] + "\n\n"
                                    + "You will be asked to choose your own password the first time you sign in.");
                    if (pauseMillis > 0) Thread.sleep(pauseMillis);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (RuntimeException ex) {
                    log.warn("Welcome email to {} failed: {}", p[1], ex.toString());
                }
            }
        });
        return copy.size();
    }
}
