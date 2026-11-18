package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    /** When a staff account is deleted, the notices it posted stay on the board under the person who deleted it. */
    @org.springframework.data.jpa.repository.Modifying
    @Query("update Notice n set n.author = :to where n.author.id = :from")
    void reassignAuthor(@org.springframework.data.repository.query.Param("from") Long from,
                        @org.springframework.data.repository.query.Param("to") com.jmit.preplacement.domain.User to);

    /** Everything, pinned first, then open before closed, then newest first. The author is loaded in the same query. */
    @Query("select n from Notice n join fetch n.author order by n.pinned desc, n.closed asc, n.createdAt desc")
    List<Notice> findBoard();
}
