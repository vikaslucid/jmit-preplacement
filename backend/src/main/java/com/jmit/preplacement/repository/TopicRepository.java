package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TopicRepository extends JpaRepository<Topic, Long> {
    List<Topic> findAllByOrderBySortOrderAsc();
    boolean existsByCode(String code);
    long countByDepartmentId(Long departmentId);

    java.util.Optional<com.jmit.preplacement.domain.Topic> findByCode(String code);
}
