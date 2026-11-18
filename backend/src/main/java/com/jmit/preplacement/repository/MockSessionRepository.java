package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.MockSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockSessionRepository extends JpaRepository<MockSession, Long> {
    void deleteByUserId(Long userId);
}
