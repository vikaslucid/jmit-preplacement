package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.QuestionReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionReportRepository extends JpaRepository<QuestionReport, Long> {

    boolean existsByQuestionIdAndUserId(Long questionId, Long userId);

    /** Rows of [questionId, reportCount] for the given questions. */
    @Query("select r.questionId, count(r) from QuestionReport r where r.questionId in :ids group by r.questionId")
    List<Object[]> countByQuestionIds(@Param("ids") Collection<Long> ids);

    @Modifying
    @Query("delete from QuestionReport r where r.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    /** A teacher who edits a question clears its reports: they referred to the old wording. */
    @Modifying
    @Query("delete from QuestionReport r where r.questionId = :questionId")
    void deleteByQuestionId(@Param("questionId") Long questionId);
}
