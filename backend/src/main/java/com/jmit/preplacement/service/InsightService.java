package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Attempt;
import com.jmit.preplacement.domain.MentorNote;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.InsightDtos.*;
import com.jmit.preplacement.repository.AttemptRepository;
import com.jmit.preplacement.repository.DailyActivityRepository;
import com.jmit.preplacement.repository.MentorNoteRepository;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Progress over time, the student detail page and mentor notes.
 *
 * <p>Who may see what: a mentor sees their own mentees; the admin (HOD) sees every student. Students see only
 * their own progress, never notes.
 */
@Service
public class InsightService {

    static final int DAYS_SHOWN = 14;
    static final int ATTEMPTS_SHOWN = 60;

    private final UserRepository users;
    private final AttemptRepository attempts;
    private final DailyActivityRepository daily;
    private final MentorNoteRepository notes;
    private final AuditService audit;

    private final DepartmentScope scope;

    public InsightService(UserRepository users, AttemptRepository attempts, DailyActivityRepository daily,
                          MentorNoteRepository notes, AuditService audit, DepartmentScope scope) {
        this.scope = scope;
        this.users = users;
        this.attempts = attempts;
        this.daily = daily;
        this.notes = notes;
        this.audit = audit;
    }

    /** A student's own history, or the history of a student a staff member may see. */
    @Transactional(readOnly = true)
    public ProgressView progress(Long userId) {
        List<Attempt> all = attempts.findByUserIdOrderByIdAsc(userId);
        List<Attempt> recent = all.size() > ATTEMPTS_SHOWN ? all.subList(all.size() - ATTEMPTS_SHOWN, all.size()) : all;
        List<AttemptPoint> points = recent.stream().map(a -> new AttemptPoint(
                a.getTopic().getName(), a.getDifficulty() == null ? null : a.getDifficulty().name(), a.getSection(),
                a.percent(), a.getScore(), a.getTotal(), a.isScored(), a.getTakenAt())).toList();

        LocalDate today = LocalDate.now(ActivityService.DAY_ZONE);
        LocalDate from = today.minusDays(DAYS_SHOWN - 1L);
        Map<LocalDate, Integer> seconds = new HashMap<>();
        daily.findByUserIdAndDayGreaterThanEqualOrderByDayAsc(userId, from)
                .forEach(d -> seconds.put(d.getDay(), d.getSeconds()));
        List<DayMinutes> days = new ArrayList<>();
        for (int i = 0; i < DAYS_SHOWN; i++) {
            LocalDate d = from.plusDays(i);
            days.add(new DayMinutes(d, seconds.getOrDefault(d, 0) / 60));
        }
        return new ProgressView(points, days);
    }

    @Transactional(readOnly = true)
    public StudentDetail detail(UserPrincipal me, Long studentId, boolean anyStudent) {
        User s = requireStudent(me, studentId, anyStudent);
        List<NoteView> noteViews = notes.findForStudent(s.getId()).stream()
                .map(n -> new NoteView(n.getId(), n.getText(), n.getFollowUpOn(), n.isDone(), n.getCreatedAt(),
                        n.getAuthor().getName(), n.getAuthor().getId().equals(me.id()))).toList();
        return new StudentDetail(s.getId(), s.getName(), s.getEmail(), s.getBatch(),
                s.getMentor() == null ? null : s.getMentor().getName(),
                s.getLastLoginAt(), s.getLastActiveAt(), ActivityService.minutes(s), s.getLoginCount(),
                inactiveDays(s, Instant.now()), progress(s.getId()), noteViews);
    }

    @Transactional
    public NoteView addNote(UserPrincipal me, Long studentId, boolean anyStudent, NoteInput in) {
        User s = requireStudent(me, studentId, anyStudent);
        String text = in.text().trim();
        if (text.isEmpty()) {
            throw ApiException.badRequest("Write something in the note.");
        }
        LocalDate today = LocalDate.now(ActivityService.DAY_ZONE);
        if (in.followUpOn() != null && (in.followUpOn().isBefore(today) || in.followUpOn().isAfter(today.plusYears(1)))) {
            throw ApiException.badRequest("Choose a follow-up date from today up to one year ahead.");
        }
        User author = users.getReferenceById(me.id());
        MentorNote n = notes.save(new MentorNote(s, author, text, in.followUpOn()));
        audit.record("note.add", s.getEmail(), "Mentor note added" + (in.followUpOn() == null ? "" : ", follow-up " + in.followUpOn()));
        return new NoteView(n.getId(), n.getText(), n.getFollowUpOn(), n.isDone(), n.getCreatedAt(), me.name(), true);
    }

    /** Ticking a follow-up off. Only the author, or the admin, may. */
    @Transactional
    public void setDone(UserPrincipal me, Long noteId, boolean done) {
        MentorNote n = notes.findById(noteId).orElseThrow(() -> ApiException.notFound("Note not found"));
        if (me.role() != Role.HOD && !n.getAuthor().getId().equals(me.id())) {
            throw ApiException.notFound("Note not found");
        }
        n.setDone(done);
    }

    /** Open follow-ups of this mentor that are due today or earlier. */
    @Transactional(readOnly = true)
    public List<DueFollowUp> due(UserPrincipal me) {
        return notes.findDueFor(me.id(), LocalDate.now(ActivityService.DAY_ZONE)).stream()
                .map(n -> new DueFollowUp(n.getId(), n.getStudent().getId(), n.getStudent().getName(),
                        n.getText(), n.getFollowUpOn())).toList();
    }

    /** Whole days since the student was last active, or null if they never were. */
    public static Integer inactiveDays(User s, Instant now) {
        Instant last = s.getLastActiveAt() != null ? s.getLastActiveAt() : s.getLastLoginAt();
        if (last == null) {
            return null;
        }
        return (int) Math.max(0, java.time.Duration.between(last, now).toDays());
    }

    private User requireStudent(UserPrincipal me, Long studentId, boolean anyStudent) {
        User s = users.findById(studentId).orElse(null);
        if (s == null || s.getRole() != Role.STUDENT
                || (!anyStudent && (s.getMentor() == null || !s.getMentor().getId().equals(me.id())))
                || (anyStudent && !scope.sees(me, s))) {
            throw ApiException.notFound("That student is not your mentee.");
        }
        return s;
    }
}
