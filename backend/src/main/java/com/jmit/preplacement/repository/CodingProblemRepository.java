package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.CodingProblem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingProblemRepository extends JpaRepository<CodingProblem, Long> {
    List<CodingProblem> findAllByOrderByIdAsc();
    boolean existsByTitleIgnoreCase(String title);
}
