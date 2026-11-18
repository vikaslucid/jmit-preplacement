package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Placement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlacementRepository extends JpaRepository<Placement, Long> {
    List<Placement> findByStudentIdOrderByOfferedOnDesc(Long studentId);
    List<Placement> findAllByOrderByOfferedOnDescIdDesc();
    void deleteByStudentId(Long studentId);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query("update Placement p set p.recordedBy = null where p.recordedBy.id = :userId")
    void clearRecorder(@org.springframework.data.repository.query.Param("userId") Long userId);
}
