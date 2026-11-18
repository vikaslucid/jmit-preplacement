package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.CodingSubmission;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, Long> {
    List<CodingSubmission> findByUserIdAndProblemIdOrderByIdDesc(Long userId, Long problemId, Pageable page);

    @Query("select distinct s.problem.id from CodingSubmission s where s.user.id = :userId and s.verdict = 'ACCEPTED'")
    List<Long> solvedProblemIds(@Param("userId") Long userId);

    @Query("select distinct s.problem.id from CodingSubmission s where s.user.id = :userId")
    List<Long> triedProblemIds(@Param("userId") Long userId);

    void deleteByUserId(Long userId);
    void deleteByProblemId(Long problemId);
}
