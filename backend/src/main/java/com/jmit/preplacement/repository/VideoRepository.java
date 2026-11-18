package com.jmit.preplacement.repository;

import com.jmit.preplacement.domain.Video;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VideoRepository extends JpaRepository<Video, Long> {
    /** Newest last, so a teacher can add lectures in order and students see them in that order. */
    List<Video> findByTopicIdOrderByIdAsc(Long topicId);
    List<Video> findAllByOrderByIdAsc();
}
