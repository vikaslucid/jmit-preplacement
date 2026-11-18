package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.PasswordReset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetRepository extends JpaRepository<PasswordReset, Long> {
    Optional<PasswordReset> findByTokenHash(String tokenHash);

    @Query("select count(r) from PasswordReset r where r.user.id = :userId and r.createdAt > :since")
    long countRecent(@Param("userId") Long userId, @Param("since") Instant since);

    @Modifying
    @Query("delete from PasswordReset r where r.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
