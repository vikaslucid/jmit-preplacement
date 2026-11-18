package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.MentorNote;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MentorNoteRepository extends JpaRepository<MentorNote, Long> {

    @Query("select n from MentorNote n join fetch n.author where n.student.id = :studentId order by n.createdAt desc")
    List<MentorNote> findForStudent(@Param("studentId") Long studentId);

    /** Open follow-ups written by this mentor that are due today or earlier, for students they still mentor. */
    @Query("""
            select n from MentorNote n join fetch n.student s
            where n.author.id = :authorId and n.done = false and n.followUpOn is not null
              and n.followUpOn <= :today and s.mentor.id = :authorId
            order by n.followUpOn asc
            """)
    List<MentorNote> findDueFor(@Param("authorId") Long authorId, @Param("today") LocalDate today);

    @Modifying
    @Query("delete from MentorNote n where n.author.id = :authorId")
    void deleteByAuthorId(@Param("authorId") Long authorId);

    @Modifying
    @Query("delete from MentorNote n where n.student.id = :studentId")
    void deleteByStudentId(@Param("studentId") Long studentId);
}
