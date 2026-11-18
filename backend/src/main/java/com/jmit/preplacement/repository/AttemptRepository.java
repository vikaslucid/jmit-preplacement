package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Attempt;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    @EntityGraph(attributePaths = "topic")
    List<Attempt> findTop10ByUserIdOrderByIdDesc(Long userId);

    List<Attempt> findByUserIdOrderByIdAsc(Long userId);

    /** takenAt, score, total, scored, track and topic id of every attempt, for streaks and badges. */
    @Query("select a.takenAt, a.score, a.total, a.scored, a.topic.track, a.topic.id from Attempt a where a.user.id = :userId")
    List<Object[]> rewardRows(@Param("userId") Long userId);

    @org.springframework.data.jpa.repository.Modifying
    @Query("delete from Attempt a where a.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    /** One student's most recent scored attempt for each (topic, level) they have tried. */
    @Query("""
            select a from Attempt a join fetch a.topic
            where a.user.id = :userId and a.scored = true
              and a.id in (select max(b.id) from Attempt b
                           where b.user.id = :userId and b.scored = true
                           group by b.topic.id, b.difficulty)
            """)
    List<Attempt> findLatestScoredForUser(@Param("userId") Long userId);

    /**
     * The same for a chosen group of students (a mentor's mentees). Only their rows are read, so a mentor's view
     * does not slow down as the whole department grows.
     */
    @Query("""
            select a from Attempt a join fetch a.topic
            where a.scored = true and a.user.id in :ids
              and a.id in (select max(b.id) from Attempt b where b.scored = true and b.user.id in :ids
                           group by b.user.id, b.topic.id, b.difficulty)
            """)
    List<Attempt> findLatestScoredForUsers(@Param("ids") java.util.Collection<Long> ids);

    /**
     * The same two lookups, but returning only the five numbers the scoring needs
     * (userId, topicId, difficulty, score, total) instead of whole Attempt objects. For the department view this
     * reads about a tenth of the data and creates no entities, which matters at thousands of students.
     */
    @Query("""
            select a.user.id, a.topic.id, a.difficulty, a.score, a.total from Attempt a
            where a.scored = true and a.user.id in :ids
              and a.id in (select max(b.id) from Attempt b where b.scored = true and b.user.id in :ids
                           group by b.user.id, b.topic.id, b.difficulty)
            """)
    List<Object[]> findLatestScoredRowsForUsers(@Param("ids") java.util.Collection<Long> ids);

    @Query("""
            select a.user.id, a.topic.id, a.difficulty, a.score, a.total from Attempt a
            where a.scored = true
              and a.id in (select max(b.id) from Attempt b where b.scored = true
                           group by b.user.id, b.topic.id, b.difficulty)
            """)
    List<Object[]> findLatestScoredRowsForAll();

    /** The same for every student at once. Used by the faculty cohort view. */
    @Query("""
            select a from Attempt a join fetch a.topic join fetch a.user
            where a.scored = true
              and a.id in (select max(b.id) from Attempt b where b.scored = true
                           group by b.user.id, b.topic.id, b.difficulty)
            """)
    List<Attempt> findLatestScoredForAll();
}
