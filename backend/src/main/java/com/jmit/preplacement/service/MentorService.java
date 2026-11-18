package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Department;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.CohortDtos.CohortResponse;
import com.jmit.preplacement.dto.CohortDtos.StudentRow;
import com.jmit.preplacement.dto.MentorDtos.*;
import com.jmit.preplacement.dto.AuthDtos.TempCredentials;
import com.jmit.preplacement.domain.Band;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Mentor and HOD rules.
 *
 * <p>A mentor only ever sees and changes their own mentees. The HOD sees everyone, creates mentors and moves
 * students between mentors. A student has at most one mentor, so two mentors never share a student.
 */
@Service
public class MentorService {

    /** Mentors are FACULTY rows; the HOD is one of them (flagged), so the HOD can mentor too. */
    private static final Set<Role> MENTOR_ROLES = EnumSet.of(Role.FACULTY);

    private final UserRepository users;
    private final AuthService auth;
    private final CohortService cohort;
    private final AuditService audit;

    private final UserDataService userData;
    private final DepartmentScope scope;
    private final DepartmentService departments;

    public MentorService(UserRepository users, AuthService auth, CohortService cohort, AuditService audit,
                         UserDataService userData, DepartmentScope scope, DepartmentService departments) {
        this.scope = scope;
        this.departments = departments;
        this.userData = userData;
        this.audit = audit;
        this.users = users;
        this.auth = auth;
        this.cohort = cohort;
    }

    // ---------- a mentor's own mentees ----------

    @Transactional(readOnly = true)
    public CohortResponse myCohort(UserPrincipal me, String band, String batch, String sort) {
        return myCohort(me, band, batch, sort, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public CohortResponse myCohort(UserPrincipal me, String band, String batch, String sort,
                                   String q, String inactive, Integer page, Integer size) {
        return cohort.cohort(users.findByRoleAndMentorIdAndApprovedTrue(Role.STUDENT, me.id()), band, batch, sort,
                q, inactive, page, size, null);
    }

    /** Adds a mentee by email: links an existing student, or creates the account with a temporary password. */
    @Transactional
    public MenteeResult addMentee(UserPrincipal me, MenteeInput in) {
        User mentor = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        String email = AuthService.normalise(in.email());
        User existing = users.findByEmail(email).orElse(null);

        if (existing != null) {
            if (existing.getRole() != Role.STUDENT) {
                throw ApiException.badRequest("That email belongs to a staff account, not a student.");
            }
            if (existing.getMentor() != null) {
                if (existing.getMentor().getId().equals(mentor.getId())) {
                    throw ApiException.conflict("This student is already your mentee.");
                }
                throw ApiException.conflict("This student already has a mentor. Ask the admin to move them.");
            }
            if (mentor.departmentId() != null && !mentor.departmentId().equals(existing.departmentId())) {
                throw ApiException.conflict("This student belongs to another department.");
            }
            existing.setMentor(mentor);
            audit.record("mentee.add", existing.getEmail(), "Linked to " + mentor.getEmail());
        cohort.invalidate();
            return new MenteeResult(existing.getId(), existing.getName(), existing.getEmail(), existing.getBatch(),
                    false, null);
        }

        if (in.name() == null || in.name().isBlank()) {
            throw ApiException.badRequest("This student has no account yet. Enter their name to create one.");
        }
        String temp = AuthService.temporaryPassword();
        // A student always belongs to their mentor's department. The Admin has none, so the Admin chooses one.
        Department dept = mentor.getDepartment() != null ? mentor.getDepartment() : departments.requireOrOnly(in.departmentId());
        User created = auth.createUser(in.name(), email, temp, Role.STUDENT, in.batch(), true);
        created.setMentor(mentor);
        created.setDepartment(dept);
        created.setMustChangePassword(true);
        audit.record("mentee.create", created.getEmail(), "Account created by " + mentor.getEmail());
        cohort.invalidate();
        return new MenteeResult(created.getId(), created.getName(), created.getEmail(), created.getBatch(), true, temp);
    }

    /** A mentor stops mentoring a student. The student keeps their account and scores and becomes unassigned. */
    @Transactional
    public void removeMentee(UserPrincipal me, Long studentId) {
        User s = users.findById(studentId).orElse(null);
        if (s == null || s.getRole() != Role.STUDENT || s.getMentor() == null
                || !s.getMentor().getId().equals(me.id())) {
            throw ApiException.notFound("That student is not your mentee.");
        }
        s.setMentor(null);
        audit.record("mentee.remove", s.getEmail(), "Removed by " + me.email());
        cohort.invalidate();
    }

    /** A mentor resets the password of one of their own mentees. */
    @Transactional
    public TempCredentials resetMenteePassword(UserPrincipal me, Long studentId) {
        User s = users.findById(studentId).orElse(null);
        if (s == null || s.getRole() != Role.STUDENT || s.getMentor() == null
                || !s.getMentor().getId().equals(me.id())) {
            throw ApiException.notFound("That student is not your mentee.");
        }
        return setTemporaryPassword(s);
    }

    /** The Admin resets anyone's password except their own; an HOD may reset mentors and students. */
    @Transactional
    public TempCredentials resetAnyPassword(UserPrincipal me, Long userId) {
        if (me.id().equals(userId)) {
            throw ApiException.badRequest("Use Change password on your Account page for your own password.");
        }
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        scope.require(me, u, "User not found");
        // The Admin controls HODs; an HOD controls mentors and students only.
        if (me.role() != Role.HOD && (u.isHead() || u.isViewer())) {
            throw ApiException.forbidden("Only the Admin can reset the password of an HOD.");
        }
        return setTemporaryPassword(u);
    }

    private static boolean isHodOrAdmin(Role r) { return r == Role.HOD || r == Role.VIEWER; }

    // ---------- signup approval ----------

    /** Students waiting for approval: all of them for the Admin or HOD, only those who chose me for a mentor. */
    @Transactional(readOnly = true)
    public List<PendingStudent> pending(UserPrincipal me) {
        List<User> list = isHodOrAdmin(me.role())
                ? users.findByRoleAndApprovedFalseOrderByCreatedAtAsc(Role.STUDENT)
                : users.findByRoleAndMentorIdAndApprovedFalseOrderByCreatedAtAsc(Role.STUDENT, me.id());
        return list.stream().filter(u -> scope.sees(me, u)).map(u -> new PendingStudent(u.getId(), u.getName(), u.getEmail(), u.getBatch(),
                u.getMentor() == null ? null : u.getMentor().getName(), u.getCreatedAt())).toList();
    }

    @Transactional
    public void approve(UserPrincipal me, Long studentId) {
        User s = pendingFor(me, studentId);
        s.setApproved(true);
        audit.record("signup.approve", s.getEmail(), "Approved by " + me.email());
        cohort.invalidate();
    }

    /** Rejecting removes the unused account completely. */
    @Transactional
    public void reject(UserPrincipal me, Long studentId) {
        User s = pendingFor(me, studentId);
        userData.rejectPending(s, me.email());
        cohort.invalidate();
    }

    private User pendingFor(UserPrincipal me, Long studentId) {
        User s = users.findById(studentId).orElse(null);
        boolean mine = s != null && s.getMentor() != null && s.getMentor().getId().equals(me.id());
        if (s == null || s.getRole() != Role.STUDENT || s.isApproved() || !(mine || isHodOrAdmin(me.role()))
                || !scope.sees(me, s)) {
            throw ApiException.notFound("No such signup request.");
        }
        return s;
    }

    private TempCredentials setTemporaryPassword(User u) {
        String temp = AuthService.temporaryPassword();
        auth.setPassword(u, temp);
        audit.record("password.reset-by-staff", u.getEmail(), "Temporary password issued");
        return new TempCredentials(u.getEmail(), temp);
    }

    // ---------- the HOD ----------

    /**
     * The whole department, or one mentor's mentees, or the students with no mentor.
     * mentorId and unassigned are mutually exclusive.
     */
    @Transactional(readOnly = true)
    public CohortResponse departmentCohort(UserPrincipal me, Long mentorId, boolean unassigned, String band, String batch, String sort) {
        return departmentCohort(me, mentorId, unassigned, band, batch, sort, null, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public CohortResponse departmentCohort(UserPrincipal me, Long mentorId, boolean unassigned, String band, String batch,
                                           String sort, String q, String inactive, Integer page, Integer size,
                                           Long departmentId) {
        if (mentorId != null && unassigned) {
            throw ApiException.badRequest("Choose either a mentor or unassigned students, not both.");
        }
        // HOD and mentors are fixed to their own department; the Admin may look at one department or at all.
        Long deptId = scope.of(me);
        if (deptId == null) deptId = departmentId;
        final Long dept = deptId;
        List<User> pool;
        if (mentorId != null) {
            scope.require(me, requireMentor(mentorId), "Mentor not found");
            pool = users.findByRoleAndMentorIdAndApprovedTrue(Role.STUDENT, mentorId);
        } else if (unassigned) {
            pool = users.findByRoleAndMentorIsNullAndApprovedTrue(Role.STUDENT);
        } else {
            pool = users.findByRoleAndApprovedTrue(Role.STUDENT);
        }
        if (dept != null) {
            pool = pool.stream().filter(u -> dept.equals(u.departmentId())).toList();
        }
        // Only the whole-department view is worth sharing between people; a mentor's or one group is cheap.
        // The cache key carries the department so one department never sees another's cached numbers.
        return cohort.cohort(pool, band, batch, sort, q, inactive, page, size,
                mentorId == null && !unassigned ? "dept-" + (dept == null ? "all" : dept) : null);
    }

    @Transactional(readOnly = true)
    public List<MentorSummary> mentors(UserPrincipal me, Long departmentId) {
        Long deptId = scope.of(me);
        if (deptId == null) deptId = departmentId;
        final Long dept = deptId;
        // One pass over the students in scope, then group by mentor, so 50 mentors do not mean 50 database scans.
        List<User> pool = users.findByRoleAndApprovedTrue(Role.STUDENT).stream()
                .filter(u -> dept == null || dept.equals(u.departmentId())).toList();
        List<StudentRow> rows = cohort.cohort(pool, null, null, "name", null, null, null, null,
                "dept-" + (dept == null ? "all" : dept)).students();
        Map<Long, List<StudentRow>> byMentor = new HashMap<>();
        for (StudentRow r : rows) {
            if (r.mentorId() != null) {
                byMentor.computeIfAbsent(r.mentorId(), k -> new ArrayList<>()).add(r);
            }
        }
        List<MentorSummary> out = new ArrayList<>();
        for (User m : users.findByRoleIn(MENTOR_ROLES)) {
            // The Admin account itself is not a department mentor row unless it mentors someone in the view.
            if (dept != null && !dept.equals(m.departmentId())) continue;
            List<StudentRow> mine = byMentor.getOrDefault(m.getId(), List.of());
            int avg = mine.isEmpty() ? 0
                    : (int) Math.round(mine.stream().mapToInt(StudentRow::readiness).average().orElse(0));
            int behind = (int) mine.stream().filter(r -> r.band() == Band.GETTING_STARTED).count();
            out.add(new MentorSummary(m.getId(), m.getName(), m.getEmail(), m.effectiveRole(), mine.size(),
                    m.getDepartment() == null ? null : m.getDepartment().getCode(), avg, behind,
                    m.getLastLoginAt(), ActivityService.minutes(m), m.getLoginCount()));
        }
        out.sort(Comparator.comparing(MentorSummary::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    @Transactional
    public MentorCreated createMentor(UserPrincipal me, MentorInput in) {
        if (Boolean.TRUE.equals(in.viewOnly()) && me.role() != Role.HOD) {
            throw ApiException.forbidden("Only the Admin can create an HOD account.");
        }
        Long mine = scope.of(me);
        Department dept = mine != null ? departments.require(mine) : departments.requireOrOnly(in.departmentId());
        String temp = AuthService.temporaryPassword();
        User m = auth.createUser(in.name(), in.email(), temp, Role.FACULTY, null, false);
        m.setDepartment(dept);
        m.setMustChangePassword(true);
        boolean isHod = Boolean.TRUE.equals(in.viewOnly());
        m.setViewer(isHod); // the stored flag keeps its old name; it now marks an HOD with full control of mentors and students
        audit.record(isHod ? "viewer.create" : "mentor.create", m.getEmail(),
                isHod ? "HOD account created" : "Mentor account created");
        cohort.invalidate();
        return new MentorCreated(m.getId(), m.getName(), m.getEmail(), temp);
    }

    /** Moves a student to another mentor, or removes their mentor when mentorId is null. */
    @Transactional
    public void assign(UserPrincipal me, Long studentId, Long mentorId) {
        User s = users.findById(studentId).orElse(null);
        if (s == null || s.getRole() != Role.STUDENT || !scope.sees(me, s)) {
            throw ApiException.notFound("Student not found");
        }
        User m = mentorId == null ? null : requireMentor(mentorId);
        if (m != null) scope.require(me, m, "Mentor not found");
        if (m != null && m.departmentId() != null && !m.departmentId().equals(s.departmentId())) {
            throw ApiException.badRequest("A student can only be mentored by someone in their own department.");
        }
        s.setMentor(m);
        audit.record("student.assign", s.getEmail(), m == null ? "Mentor removed" : "Assigned to " + m.getEmail());
        cohort.invalidate();
    }

    /**
     * Admin only: moves a student or mentor to another department. A student whose mentor is in a different
     * department loses that mentor; a mentor's students in the old department become unassigned.
     */
    @Transactional
    public void moveDepartment(UserPrincipal me, Long userId, Long departmentId) {
        if (!DepartmentScope.isAdmin(me)) throw ApiException.forbidden("Only the Admin can move people between departments.");
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.isHead()) throw ApiException.badRequest("The Admin account belongs to no department.");
        Department d = departments.require(departmentId);
        if (u.getRole() == Role.STUDENT) {
            if (u.getMentor() != null && !d.getId().equals(u.getMentor().departmentId())) u.setMentor(null);
        } else {
            for (User s : users.findByRoleAndMentorIdAndApprovedTrue(Role.STUDENT, u.getId())) {
                if (!d.getId().equals(s.departmentId())) s.setMentor(null);
            }
        }
        u.setDepartment(d);
        audit.record("account.move-department", u.getEmail(), "Moved to " + d.getCode() + " by " + me.email());
        cohort.invalidate();
    }

    /**
     * Nominates a mentor as a department admin (HOD), or turns an HOD back into a mentor.
     * The super admin may do this in any department; an HOD only inside their own department and never to themselves
     * (so a department cannot lock itself out). An HOD manages people instead of mentoring them, so a nominated
     * mentor's own students become unassigned and can be given to another mentor.
     */
    @Transactional
    public void setDepartmentAdmin(UserPrincipal me, Long userId, boolean admin) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        scope.require(me, u, "User not found");
        if (u.getRole() != Role.FACULTY || u.isHead()) throw ApiException.badRequest("Only a mentor can be made a department admin.");
        if (u.getDepartment() == null) throw ApiException.badRequest("Put this person in a department first.");
        if (!admin && u.getId().equals(me.id())) throw ApiException.forbidden("Ask the super admin if you want to step down.");
        if (u.isViewer() == admin) return;                       // already in that state
        if (admin) {
            for (User s : users.findByRoleAndMentorIdAndApprovedTrue(Role.STUDENT, u.getId())) s.setMentor(null);
        }
        u.setViewer(admin);
        audit.record(admin ? "account.make-dept-admin" : "account.remove-dept-admin", u.getEmail(), "By " + me.email());
        cohort.invalidate();
    }

    // ---------- edit and delete accounts ----------

    /** True when this person may manage that account: the Admin manages everyone, an HOD manages mentors and students. */
    private static boolean mayManage(UserPrincipal me, User target) {
        if (target.isHead()) return false;                                   // the Admin account is never managed here
        if (target.isViewer()) return me.role() == Role.HOD;                 // HODs are managed by the Admin only
        return true;
    }

    /** Admin or HOD: change the name, email (and batch for a student) of a mentor or student. */
    @Transactional
    public MenteeResult editAccount(UserPrincipal me, Long userId, AccountEdit in) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        scope.require(me, u, "User not found");
        if (!mayManage(me, u)) throw ApiException.forbidden("You cannot change this account.");
        return applyEdit(u, in, me.email());
    }

    /** A mentor changes the details of one of their own mentees. */
    @Transactional
    public MenteeResult editMentee(UserPrincipal me, Long studentId, AccountEdit in) {
        User s = ownMentee(me, studentId);
        return applyEdit(s, in, me.email());
    }

    private MenteeResult applyEdit(User u, AccountEdit in, String by) {
        String email = AuthService.normalise(in.email());
        if (!email.equals(u.getEmail()) && users.existsByEmail(email)) {
            throw ApiException.conflict("Another account already uses this email.");
        }
        String before = u.getName() + " <" + u.getEmail() + ">";
        u.setName(in.name().trim());
        u.setEmail(email);
        if (u.getRole() == Role.STUDENT) {
            u.setBatch(in.batch() == null || in.batch().isBlank() ? null : in.batch().trim());
        }
        audit.record("account.edit", email, "Changed by " + by + ", was " + before);
        cohort.invalidate();
        return new MenteeResult(u.getId(), u.getName(), u.getEmail(), u.getBatch(), false, null);
    }

    /** Admin or HOD: delete a mentor (or, for the Admin, an HOD) who has left. Their students become unassigned. */
    @Transactional
    public void deleteStaff(UserPrincipal me, Long userId) {
        if (me.id().equals(userId)) throw ApiException.badRequest("You cannot delete your own account.");
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        scope.require(me, u, "User not found");
        if (u.getRole() != Role.FACULTY || !mayManage(me, u)) throw ApiException.forbidden("You cannot delete this account.");
        User actor = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        audit.record("account.delete-staff", u.getEmail(), "Deleted by " + me.email() + "; their students are now unassigned");
        userData.deleteStaff(u, actor);
    }

    /** A mentor permanently deletes one of their own mentees, for example when the student has left JMIT. */
    @Transactional
    public void deleteMentee(UserPrincipal me, Long studentId) {
        User s = ownMentee(me, studentId);
        audit.record("account.delete-by-mentor", s.getEmail(), "Deleted by " + me.email());
        userData.deleteStudentAccount(s);
    }

    private User ownMentee(UserPrincipal me, Long studentId) {
        User s = users.findById(studentId).orElse(null);
        if (s == null || s.getRole() != Role.STUDENT || s.getMentor() == null || !s.getMentor().getId().equals(me.id())) {
            throw ApiException.notFound("That student is not your mentee.");
        }
        return s;
    }

    private User requireMentor(Long id) {
        User m = users.findById(id).orElse(null);
        if (m == null || !MENTOR_ROLES.contains(m.getRole()) || m.isViewer()) {
            throw ApiException.notFound("Mentor not found");
        }
        return m;
    }
}
