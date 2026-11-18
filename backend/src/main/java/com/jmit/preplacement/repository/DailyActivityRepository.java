package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.DailyActivity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DailyActivityRepository extends JpaRepository<DailyActivity, Long> {

    List<DailyActivity> findByUserIdAndDayGreaterThanEqualOrderByDayAsc(Long userId, LocalDate from);

    /** Atomic add. Returns 0 when there is no row for that day yet. */
    @Modifying
    @Query("update DailyActivity d set d.seconds = d.seconds + :secs where d.userId = :userId and d.day = :day")
    int addSeconds(@Param("userId") Long userId, @Param("day") LocalDate day, @Param("secs") int secs);

    @Modifying
    @Query("delete from DailyActivity d where d.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
