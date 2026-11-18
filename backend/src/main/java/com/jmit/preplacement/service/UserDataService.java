package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Attempt;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.AttemptRepository;
import com.jmit.preplacement.repository.PasswordResetRepository;
import com.jmit.preplacement.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A student's right to see and remove their own data: export everything the app holds about them, and delete it.
 * Whenever a new table that refers to a student is added, deleteStudent must remove its rows too.
 */
@Service
public class UserDataService {

    public record ExportedAttempt(String topic, String level, String section, int score, int total,
                                  boolean scored, Instant takenAt) { }

    public record ExportedNote(Instant writtenAt, String writtenBy, String text, java.time.LocalDate followUpOn, boolean done) { }

    public record Export(Map<String, Object> profile, Map<String, Object> activity, List<ExportedAttempt> attempts,
                         List<ExportedNote> mentorNotes) { }

    private final UserRepository users;
    private final AttemptRepository attempts;
    private final PasswordResetRepository resets;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final com.jmit.preplacement.repository.MentorNoteRepository notes;
    private final com.jmit.preplacement.repository.DailyActivityRepository daily;
    private final com.jmit.preplacement.repository.QuestionReportRepository questionReports;
    private final CohortService cohort;
    private final DepartmentScope scope;
    private final com.jmit.preplacement.repository.PlacementRepository placements;
    private final com.jmit.preplacement.repository.MockSessionRepository mocks;
    private final com.jmit.preplacement.repository.CodingSubmissionRepository codingSubmissions;
    private final com.jmit.preplacement.repository.NoticeRepository noticeRepo;

    public UserDataService(UserRepository users, AttemptRepository attempts, PasswordResetRepository resets,
                           PasswordEncoder encoder, AuditService audit,
                           com.jmit.preplacement.repository.MentorNoteRepository notes,
                           com.jmit.preplacement.repository.DailyActivityRepository daily,
                           com.jmit.preplacement.repository.QuestionReportRepository questionReports,
                           CohortService cohort,
                           com.jmit.preplacement.repository.NoticeRepository noticeRepo,
                           DepartmentScope scope,
                           com.jmit.preplacement.repository.PlacementRepository placements,
                           com.jmit.preplacement.repository.MockSessionRepository mocks,
                           com.jmit.preplacement.repository.CodingSubmissionRepository codingSubmissions) {
        this.mocks = mocks;
        this.codingSubmissions = codingSubmissions;
        this.scope = scope;
        this.placements = placements;
        this.noticeRepo = noticeRepo;
        this.cohort = cohort;
        this.questionReports = questionReports;
        this.notes = notes;
        this.daily = daily;
        this.users = users;
        this.attempts = attempts;
        this.resets = resets;
        this.encoder = encoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Export export(Long userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("name", u.getName());
        profile.put("email", u.getEmail());
        profile.put("batch", u.getBatch());
        profile.put("whatsappNumber", u.getPhone());
        profile.put("whatsappReminders", u.isWhatsappOptIn());
        profile.put("role", u.effectiveRole());
        profile.put("mentor", u.getMentor() == null ? null : u.getMentor().getName());
        profile.put("accountCreatedAt", u.getCreatedAt());
        profile.put("privacyNoticeAcceptedAt", u.getConsentAt());
        Map<String, Object> activity = new LinkedHashMap<>();
        activity.put("lastLoginAt", u.getLastLoginAt());
        activity.put("lastActiveAt", u.getLastActiveAt());
        activity.put("loginCount", u.getLoginCount());
        activity.put("minutesSpent", ActivityService.minutes(u));
        List<ExportedAttempt> list = attempts.findByUserIdOrderByIdAsc(userId).stream().map(a -> new ExportedAttempt(
                a.getTopic().getName(), a.getDifficulty() == null ? null : a.getDifficulty().name(), a.getSection(),
                a.getScore(), a.getTotal(), a.isScored(), a.getTakenAt())).toList();
        // Mentor notes are personal data about the student, so a data export includes them (privacy notice says so).
        List<ExportedNote> noteList = notes.findForStudent(userId).stream().map(n -> new ExportedNote(
                n.getCreatedAt(), n.getAuthor().getName(), n.getText(), n.getFollowUpOn(), n.isDone())).toList();
        return new Export(profile, activity, list, noteList);
    }

    @Transactional(readOnly = true)
    public com.jmit.preplacement.dto.ContactDtos.ContactView contact(Long userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        return new com.jmit.preplacement.dto.ContactDtos.ContactView(u.getPhone(), u.isWhatsappOptIn());
    }

    /** Saves the WhatsApp number. Reminders need both a valid number and the opt-in. */
    @Transactional
    public com.jmit.preplacement.dto.ContactDtos.ContactView saveContact(
            Long userId, com.jmit.preplacement.dto.ContactDtos.ContactRequest in) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        String digits = in.phone() == null ? "" : in.phone().replaceAll("[\\s+()-]", "");
        if (digits.isEmpty()) {
            u.setPhone(null);
            u.setWhatsappOptIn(false);
        } else {
            if (!digits.matches("\\d{10,15}")) {
                throw ApiException.badRequest("Enter a phone number with 10 to 15 digits.");
            }
            if (digits.length() == 10) {
                digits = "91" + digits;
            }
            u.setPhone(digits);
            u.setWhatsappOptIn(in.whatsappOptIn());
        }
        return new com.jmit.preplacement.dto.ContactDtos.ContactView(u.getPhone(), u.isWhatsappOptIn());
    }

    /** The HOD deletes a student (for example on request, or after they leave). */
    @Transactional
    public void deleteByHod(com.jmit.preplacement.security.UserPrincipal me, Long studentId) {
        User u = users.findById(studentId).orElse(null);
        if (u == null || u.getRole() != Role.STUDENT || !scope.sees(me, u)) {
            throw ApiException.notFound("Student not found");
        }
        audit.record("account.delete-by-hod", u.getEmail(), "Deleted with all quiz history");
        deleteStudent(u);
    }

    /**
     * Deletes a mentor or HOD account (for example when they leave JMIT). Their students stay, with no mentor, so the
     * HOD can give them to someone else. Notes the mentor wrote are deleted with them; notices they posted stay on
     * the board and move to the person doing the deletion.
     */
    @Transactional
    public void deleteStaff(User staff, User actor) {
        for (User s : users.findByMentorId(staff.getId())) {
            s.setMentor(null);
        }
        users.flush();
        notes.deleteByAuthorId(staff.getId());
        placements.clearRecorder(staff.getId());
        noticeRepo.reassignAuthor(staff.getId(), actor);
        deleteStudent(staff);
    }

    /** A signup that staff turned down: the account never did anything, so it is removed. */
    public void rejectPending(User u, String byEmail) {
        audit.record("signup.reject", u.getEmail(), "Rejected by " + byEmail);
        deleteStudent(u);
    }

    /** Used by MentorService when a mentor deletes their own mentee. */
    @Transactional
    public void deleteStudentAccount(User u) {
        deleteStudent(u);
    }

    private void deleteStudent(User u) {
        notes.deleteByStudentId(u.getId());
        placements.deleteByStudentId(u.getId());
        questionReports.deleteByUserId(u.getId());
        daily.deleteByUserId(u.getId());
        mocks.deleteByUserId(u.getId());
        codingSubmissions.deleteByUserId(u.getId());
        attempts.deleteByUserId(u.getId());
        resets.deleteByUserId(u.getId());
        users.delete(u);
        cohort.invalidate(); // the saved department numbers still count this student
    }
}
