package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Department;
import com.jmit.preplacement.domain.Placement;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.PlacementDtos.*;
import com.jmit.preplacement.repository.DepartmentRepository;
import com.jmit.preplacement.repository.PlacementRepository;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Placement outcomes. Who may do what:
 * the Admin sees and records for every department; an HOD for their own department; a mentor for their own mentees;
 * a student reads only their own offers. The package figure is shown only to those staff and to the student themself.
 */
@Service
public class PlacementService {

    private final PlacementRepository placements;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final DepartmentScope scope;
    private final AuditService audit;

    public PlacementService(PlacementRepository placements, UserRepository users, DepartmentRepository departments,
                            DepartmentScope scope, AuditService audit) {
        this.placements = placements;
        this.users = users;
        this.departments = departments;
        this.scope = scope;
        this.audit = audit;
    }

    /** The offers this person may see, newest first. */
    @Transactional(readOnly = true)
    public List<PlacementView> list(UserPrincipal me, Long departmentId) {
        if (me.role() == Role.STUDENT) {
            return placements.findByStudentIdOrderByOfferedOnDesc(me.id()).stream().map(PlacementService::view).toList();
        }
        Long dept = scope.of(me);
        if (dept == null) dept = departmentId;
        final Long d = dept;
        return placements.findAllByOrderByOfferedOnDescIdDesc().stream()
                .filter(p -> mayRecordFor(me, p.getStudent()))
                .filter(p -> d == null || d.equals(p.getStudent().departmentId()))
                .map(PlacementService::view).toList();
    }

    @Transactional
    public PlacementView add(UserPrincipal me, PlacementInput in) {
        if (me.role() == Role.STUDENT) throw ApiException.forbidden("Only staff record placements.");
        User student = users.findByEmail(in.studentEmail().trim().toLowerCase(Locale.ROOT))
                .filter(u -> u.getRole() == Role.STUDENT)
                .filter(u -> mayRecordFor(me, u))
                .orElseThrow(() -> ApiException.notFound("No student with this email in your group."));
        User author = users.findById(me.id()).orElseThrow();
        LocalDate on = in.offeredOn() == null ? LocalDate.now() : in.offeredOn();
        if (on.isAfter(LocalDate.now().plusDays(1))) throw ApiException.badRequest("The offer date cannot be in the future.");
        Placement p = placements.save(new Placement(student, author, in.company().trim(),
                blankToNull(in.jobRole()), in.packageLpa(), on));
        audit.record("placement.add", student.getEmail(), "Offer from " + p.getCompany());
        return view(p);
    }

    @Transactional
    public void delete(UserPrincipal me, Long id) {
        Placement p = placements.findById(id).orElseThrow(() -> ApiException.notFound("Placement not found"));
        if (me.role() == Role.STUDENT || !mayRecordFor(me, p.getStudent())) throw ApiException.notFound("Placement not found");
        audit.record("placement.delete", p.getStudent().getEmail(), "Removed offer from " + p.getCompany());
        placements.delete(p);
    }

    /** Placement numbers per department and for the whole college (Admin), or just the HOD's department. */
    @Transactional(readOnly = true)
    public StatsResponse stats(UserPrincipal me) {
        Long mine = scope.of(me);
        List<Department> depts = departments.findAllByOrderByNameAsc().stream()
                .filter(d -> mine == null || d.getId().equals(mine)).toList();
        List<User> students = users.findByRoleAndApprovedTrue(Role.STUDENT);
        List<Placement> all = placements.findAll();
        List<DeptStats> rows = new ArrayList<>();
        List<PlacementStats.Offer> totalOffers = new ArrayList<>();
        int totalStudents = 0;
        for (Department d : depts) {
            int n = (int) students.stream().filter(s -> d.getId().equals(s.departmentId())).count();
            List<PlacementStats.Offer> offers = all.stream()
                    .filter(p -> d.getId().equals(p.getStudent().departmentId()))
                    .map(p -> new PlacementStats.Offer(p.getStudent().getId(), p.getCompany(), p.getPackageLpa())).toList();
            rows.add(PlacementStats.compute(d.getCode(), n, offers));
            totalStudents += n;
            totalOffers.addAll(offers);
        }
        return new StatsResponse(PlacementStats.compute(mine == null ? "College" : rows.isEmpty() ? "-" : rows.get(0).department(),
                totalStudents, totalOffers), rows);
    }

    private boolean mayRecordFor(UserPrincipal me, User student) {
        if (me.role() == Role.FACULTY) {
            return student.getMentor() != null && student.getMentor().getId().equals(me.id());
        }
        return scope.sees(me, student);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static PlacementView view(Placement p) {
        User s = p.getStudent();
        return new PlacementView(p.getId(), s.getId(), s.getName(), s.getDepartment() == null ? null : s.getDepartment().getCode(),
                s.getBatch(), p.getCompany(), p.getJobRole(), p.getPackageLpa(), p.getOfferedOn());
    }
}
