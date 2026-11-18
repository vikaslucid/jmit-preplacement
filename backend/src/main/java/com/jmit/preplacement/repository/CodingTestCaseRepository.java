package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.CodingTestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingTestCaseRepository extends JpaRepository<CodingTestCase, Long> {
    List<CodingTestCase> findByProblemIdOrderByPositionAsc(Long problemId);
    void deleteByProblemId(Long problemId);
}
