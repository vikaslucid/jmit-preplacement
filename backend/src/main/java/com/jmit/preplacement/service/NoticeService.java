package com.jmit.preplacement.service;

import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.domain.Department;
import com.jmit.preplacement.domain.Notice;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.NoticeDtos.*;
import com.jmit.preplacement.repository.NoticeRepository;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The placement notice board.
 *
 * <p>Posting is for the Admin and HOD (enforced in SecurityConfig). Reading is for every logged-in person. A student
 * sees a notice only if it is for everyone or for their own batch; staff see all notices.
 *
 * <p>When the poster ticks "email students", the emails are sent one by one on a background thread with a short pause
 * between them, so posting returns at once and a mail provider's sending limits are respected.
 */
@Service
public class NoticeService {

    private static final Logger log = LoggerFactory.getLogger(NoticeService.class);

    private final NoticeRepository notices;
    private final UserRepository users;
    private final AuditService audit;
    private final Mailer mailer;
    private final String publicUrl;
    private final DepartmentScope scope;
    private final DepartmentService departments;
    /** One worker, so emails go out in order and never in parallel bursts. */
    private final ExecutorService mailQueue = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "notice-mail");
        t.setDaemon(true);
        return t;
    });
    /** Pause between emails in milliseconds. Tests set it to 0. */
    private final long pauseMillis;

    public NoticeService(NoticeRepository notices, UserRepository users, AuditService audit, Mailer mailer,
                         AppProperties props,
                         @org.springframework.beans.factory.annotation.Value("${app.notices.mail-pause-ms:200}") long pauseMillis,
                         DepartmentScope scope, DepartmentService departments) {
        this.scope = scope;
        this.departments = departments;
        this.notices = notices;
        this.users = users;
        this.audit = audit;
        this.mailer = mailer;
        this.pauseMillis = Math.max(0, pauseMillis);
        this.publicUrl = props.mail().publicUrl() == null ? "" : props.mail().publicUrl().replaceAll("/+$", "");
    }

    // ---------- reading ----------

    @Transactional(readOnly = true)
    public NoticeBoard board(UserPrincipal me) {
        User u = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        Instant seen = u.getNoticesSeenAt();
        List<NoticeView> list = notices.findBoard().stream()
                .filter(n -> visibleTo(n, u))
                .map(n -> view(n, seen)).toList();
        return new NoticeBoard(list, (int) list.stream().filter(NoticeView::isNew).count());
    }

    /** Small and cheap: used by the menu badge on every page. */
    @Transactional(readOnly = true)
    public NewCount newCount(UserPrincipal me) {
        return new NewCount(board(me).newCount());
    }

    /** The person has looked at the board: nothing is "new" any more. */
    @Transactional
    public void markSeen(UserPrincipal me) {
        users.findById(me.id()).ifPresent(u -> u.setNoticesSeenAt(Instant.now()));
    }

    // ---------- posting ----------

    @Transactional
    public NoticeCreated create(UserPrincipal me, NoticeInput in) {
        User author = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        Notice n = new Notice(author);
        apply(n, in);
        n.setDepartment(postingDepartment(me, in));
        notices.save(n);
        audit.record("notice.create", n.getCompany(), "Posted: " + n.getTitle());
        int queued = 0;
        if (Boolean.TRUE.equals(in.emailStudents())) {
            queued = queueEmails(n);
        }
        return new NoticeCreated(view(n, null), queued);
    }

    @Transactional
    public NoticeView update(Long id, NoticeInput in, Boolean closed) {
        Notice n = manageable(id);
        apply(n, in);
        n.setDepartment(postingDepartment(current(), in));
        if (closed != null) {
            n.setClosed(closed);
        }
        audit.record("notice.update", n.getCompany(), "Edited: " + n.getTitle());
        return view(n, null);
    }

    @Transactional
    public void setClosed(Long id, boolean closed) {
        Notice n = manageable(id);
        n.setClosed(closed);
        audit.record(closed ? "notice.close" : "notice.reopen", n.getCompany(), n.getTitle());
    }

    @Transactional
    public void delete(Long id) {
        Notice n = manageable(id);
        audit.record("notice.delete", n.getCompany(), "Deleted: " + n.getTitle());
        notices.delete(n);
    }

    // ---------- helpers ----------

    private static UserPrincipal current() {
        return (UserPrincipal) org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();
    }

    /** An HOD posts for their own department. The Admin chooses a department, or none to reach every department. */
    private Department postingDepartment(UserPrincipal me, NoticeInput in) {
        Long mine = scope.of(me);
        if (mine != null) return departments.require(mine);
        return in.departmentId() == null ? null : departments.require(in.departmentId());
    }

    /** The notice, if this person may change it: the Admin any; an HOD only notices of their own department. */
    private Notice manageable(Long id) {
        Notice n = notices.findById(id).orElseThrow(() -> ApiException.notFound("Notice not found"));
        Long mine = scope.of(current());
        if (mine != null && !mine.equals(n.getDepartment() == null ? null : n.getDepartment().getId())) {
            throw ApiException.notFound("Notice not found");
        }
        return n;
    }

    private static void apply(Notice n, NoticeInput in) {
        n.setTitle(in.title().trim());
        n.setCompany(in.company().trim());
        n.setRoleTitle(blankToNull(in.roleTitle()));
        n.setDetails(in.details().trim());
        n.setEligibility(blankToNull(in.eligibility()));
        n.setDriveDate(in.driveDate());
        n.setLastDate(in.lastDate());
        n.setApplyLink(blankToNull(in.applyLink()));
        n.setTargetBatch(blankToNull(in.targetBatch()));
        n.setPinned(Boolean.TRUE.equals(in.pinned()));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Staff see every notice; a student sees those for everyone or for their own batch. */
    static boolean visibleTo(Notice n, User u) {
        if (u.isHead()) {
            return true;                                          // the Admin sees every notice
        }
        if (n.getDepartment() != null && !n.getDepartment().getId().equals(u.departmentId())) {
            return false;                                         // meant for another department
        }
        if (u.getRole() != Role.STUDENT || n.getTargetBatch() == null) {
            return true;
        }
        return n.getTargetBatch().equalsIgnoreCase(u.getBatch() == null ? "" : u.getBatch());
    }

    private NoticeView view(Notice n, Instant seen) {
        boolean passed = n.getLastDate() != null && n.getLastDate().isBefore(LocalDate.now(ActivityService.DAY_ZONE));
        boolean fresh = !n.isClosed() && (seen == null || n.getCreatedAt().isAfter(seen));
        return new NoticeView(n.getId(), n.getTitle(), n.getCompany(), n.getRoleTitle(), n.getDetails(),
                n.getEligibility(), n.getDriveDate(), n.getLastDate(), n.getApplyLink(), n.getTargetBatch(),
                n.isPinned(), n.isClosed(), passed, n.getAuthor().getName(), n.getCreatedAt(), fresh,
                n.getDepartment() == null ? null : n.getDepartment().getCode());
    }

    /** Works out who may see the notice and queues one email each. Returns how many were queued. */
    private int queueEmails(Notice n) {
        List<User> to = users.findByRoleAndApprovedTrue(Role.STUDENT).stream().filter(s -> visibleTo(n, s)).toList();
        String subject = "Placement opportunity: " + n.getCompany()
                + (n.getRoleTitle() == null ? "" : " (" + n.getRoleTitle() + ")");
        StringBuilder body = new StringBuilder();
        body.append("A new placement notice has been posted for JMIT students.\n\n")
                .append(n.getTitle()).append("\n")
                .append("Company: ").append(n.getCompany()).append("\n");
        if (n.getRoleTitle() != null) body.append("Role: ").append(n.getRoleTitle()).append("\n");
        if (n.getEligibility() != null) body.append("Eligibility: ").append(n.getEligibility()).append("\n");
        if (n.getDriveDate() != null) body.append("Drive date: ").append(n.getDriveDate()).append("\n");
        if (n.getLastDate() != null) body.append("Apply by: ").append(n.getLastDate()).append("\n");
        body.append("\n").append(n.getDetails()).append("\n");
        if (n.getApplyLink() != null) body.append("\nApply / read more: ").append(n.getApplyLink()).append("\n");
        if (!publicUrl.isEmpty()) body.append("\nSee all notices: ").append(publicUrl).append("/#/notices\n");
        String text = body.toString();
        List<String> emails = to.stream().map(User::getEmail).toList();
        mailQueue.submit(() -> {
            for (String e : emails) {
                try {
                    mailer.send(e, subject, text);
                    if (pauseMillis > 0) Thread.sleep(pauseMillis);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (RuntimeException ex) {
                    log.warn("Notice email to {} failed: {}", e, ex.toString());
                }
            }
        });
        return emails.size();
    }
}
