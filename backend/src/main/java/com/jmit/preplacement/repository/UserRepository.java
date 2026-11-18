package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRole(Role role);
    List<User> findByRoleIn(Collection<Role> roles);
    List<User> findByRoleAndMentorId(Role role, Long mentorId);
    List<User> findByRoleAndMentorIsNull(Role role);
    List<User> findByMentorId(Long mentorId);
    boolean existsByHeadTrue();
    long countByRoleAndDepartmentId(Role role, Long departmentId);
    // Lists of students shown to staff only ever contain approved students.
    List<User> findByRoleAndApprovedTrue(Role role);
    List<User> findByRoleAndMentorIdAndApprovedTrue(Role role, Long mentorId);
    List<User> findByRoleAndMentorIsNullAndApprovedTrue(Role role);
    List<User> findByRoleAndApprovedFalseOrderByCreatedAtAsc(Role role);
    List<User> findByRoleAndMentorIdAndApprovedFalseOrderByCreatedAtAsc(Role role, Long mentorId);

    /** Row lock for read-modify-write updates, so two simultaneous requests cannot overwrite each other (the I in ACID). */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id")
    java.util.Optional<User> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}
