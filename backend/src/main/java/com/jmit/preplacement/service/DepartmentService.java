package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Department;
import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.dto.DepartmentDtos.DepartmentInput;
import com.jmit.preplacement.dto.DepartmentDtos.DepartmentView;
import com.jmit.preplacement.repository.DepartmentRepository;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Departments of the college. The Admin creates, renames and removes them; an HOD sees only their own. */
@Service
public class DepartmentService {

    private final DepartmentRepository departments;
    private final UserRepository users;
    private final TopicRepository topics;
    private final DepartmentScope scope;
    private final AuditService audit;

    public DepartmentService(DepartmentRepository departments, UserRepository users, TopicRepository topics,
                             DepartmentScope scope, AuditService audit) {
        this.departments = departments;
        this.users = users;
        this.topics = topics;
        this.scope = scope;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<DepartmentView> list(UserPrincipal me) {
        Long mine = scope.of(me);
        return departments.findAllByOrderByNameAsc().stream()
                .filter(d -> mine == null || d.getId().equals(mine))
                .map(this::view).toList();
    }

    @Transactional
    public DepartmentView create(UserPrincipal me, DepartmentInput in) {
        requireAdmin(me);
        String code = in.code().trim().toUpperCase(Locale.ROOT);
        String name = in.name().trim();
        if (departments.existsByCodeIgnoreCase(code)) throw ApiException.conflict("A department with this code already exists.");
        if (departments.existsByNameIgnoreCase(name)) throw ApiException.conflict("A department with this name already exists.");
        Department d = departments.save(new Department(code, name));
        audit.record("department.create", code, "Created " + name);
        return view(d);
    }

    @Transactional
    public DepartmentView update(UserPrincipal me, Long id, DepartmentInput in) {
        requireAdmin(me);
        Department d = departments.findById(id).orElseThrow(() -> ApiException.notFound("Department not found"));
        String code = in.code().trim().toUpperCase(Locale.ROOT);
        String name = in.name().trim();
        if (!code.equalsIgnoreCase(d.getCode()) && departments.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("A department with this code already exists.");
        }
        if (!name.equalsIgnoreCase(d.getName()) && departments.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A department with this name already exists.");
        }
        audit.record("department.update", code, "Was " + d.getCode() + " / " + d.getName());
        d.setCode(code);
        d.setName(name);
        return view(d);
    }

    /** Only an empty department can be removed, so nobody's account or content is ever orphaned. */
    @Transactional
    public void delete(UserPrincipal me, Long id) {
        requireAdmin(me);
        Department d = departments.findById(id).orElseThrow(() -> ApiException.notFound("Department not found"));
        DepartmentView v = view(d);
        if (v.students() + v.staff() + v.topics() > 0) {
            throw ApiException.conflict("This department still has people or topics. Move or remove them first.");
        }
        audit.record("department.delete", d.getCode(), "Deleted " + d.getName());
        departments.delete(d);
    }

    /**
     * The department with this id. When no id is given and the college has exactly one department, that one is used,
     * so an Admin of a single-department install never has to pick it.
     */
    @Transactional(readOnly = true)
    public Department requireOrOnly(Long id) {
        if (id == null && departments.count() == 1) {
            return departments.findFirstByOrderByIdAsc().orElseThrow();
        }
        return require(id);
    }

    /** The department with this id, or a clear error. */
    @Transactional(readOnly = true)
    public Department require(Long id) {
        if (id == null) throw ApiException.badRequest("Choose a department.");
        return departments.findById(id).orElseThrow(() -> ApiException.badRequest("That department does not exist."));
    }

    private DepartmentView view(Department d) {
        int students = (int) users.countByRoleAndDepartmentId(Role.STUDENT, d.getId());
        int staff = (int) users.countByRoleAndDepartmentId(Role.FACULTY, d.getId());
        int topicCount = (int) topics.countByDepartmentId(d.getId());
        return new DepartmentView(d.getId(), d.getCode(), d.getName(), students, staff, topicCount);
    }

    private static void requireAdmin(UserPrincipal me) {
        if (!DepartmentScope.isAdmin(me)) throw ApiException.forbidden("Only the Admin can manage departments.");
    }
}
