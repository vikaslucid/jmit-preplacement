package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Question;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** Loads the options in the same query so callers outside a transaction can still read them. */
    @EntityGraph(attributePaths = "options")
    List<Question> findByTopicIdOrderBySortOrderAsc(Long topicId);

    /** Only the questions students may see (not removed by faculty). */
    @EntityGraph(attributePaths = "options")
    @Query("select q from Question q where q.topic.id = :topicId and q.active = true order by q.sortOrder asc")
    List<Question> findActiveByTopic(@org.springframework.data.repository.query.Param("topicId") Long topicId);

    /**
     * Adds one answer to a question's statistics. Done as a single UPDATE so two students answering at the same
     * moment cannot overwrite each other's count.
     */
    @org.springframework.data.jpa.repository.Modifying
    @Query("update Question q set q.timesAnswered = q.timesAnswered + 1 where q.id = :id")
    void recordWrongAnswer(@org.springframework.data.repository.query.Param("id") Long id);

    @org.springframework.data.jpa.repository.Modifying
    @Query("update Question q set q.timesAnswered = q.timesAnswered + 1, q.timesCorrect = q.timesCorrect + 1 where q.id = :id")
    void recordCorrectAnswer(@org.springframework.data.repository.query.Param("id") Long id);

    /** Rows of [topicId, questionCount] for active questions. */
    @Query("select q.topic.id, count(q) from Question q where q.active = true group by q.topic.id")
    List<Object[]> countByTopic();
}
