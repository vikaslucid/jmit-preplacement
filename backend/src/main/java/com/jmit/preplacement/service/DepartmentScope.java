package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The one place that decides which department's people a staff member may see and change.
 *
 * <p>The Admin (role HOD in the code) works at college level and sees every department. An HOD (role VIEWER) and a
 * mentor (role FACULTY) belong to one department and only ever see and change people and content of that department.
 * Every staff service calls this before it touches a student, mentor or topic, so a mistake in one screen cannot
 * leak another department's data.
 */
@Service
public class DepartmentScope {

    private final UserRepository users;

    public DepartmentScope(UserRepository users) {
        this.users = users;
    }

    public static boolean isAdmin(UserPrincipal me) {
        return me.role() == Role.HOD;
    }

    /** The caller's department id, or null for the Admin (meaning "all departments"). */
    @Transactional(readOnly = true)
    public Long of(UserPrincipal me) {
        if (isAdmin(me)) {
            return null;
        }
        User u = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.departmentId() == null) {
            throw ApiException.forbidden("Your account has no department yet. Ask the Admin to set it.");
        }
        return u.departmentId();
    }

    /** May this staff member see and manage this person (or other department-owned thing)? */
    @Transactional(readOnly = true)
    public boolean sees(UserPrincipal me, User target) {
        Long mine = of(me);
        return mine == null || mine.equals(target.departmentId());
    }

    /** Same, but answers "not found" so another department's people look like they do not exist. */
    @Transactional(readOnly = true)
    public void require(UserPrincipal me, User target, String notFoundMessage) {
        if (!sees(me, target)) {
            throw ApiException.notFound(notFoundMessage);
        }
    }
}
