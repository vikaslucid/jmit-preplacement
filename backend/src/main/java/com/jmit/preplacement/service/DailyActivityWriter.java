package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.DailyActivity;
import com.jmit.preplacement.repository.DailyActivityRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adds seconds to a person's row for a day. It runs in its own transaction so that, if two pings race to create
 * the same day's row, the loser fails on its own and can simply retry, without spoiling the caller's transaction.
 */
@Component
public class DailyActivityWriter {

    private final DailyActivityRepository repo;

    public DailyActivityWriter(DailyActivityRepository repo) {
        this.repo = repo;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void add(Long userId, LocalDate day, int seconds) {
        if (repo.addSeconds(userId, day, seconds) == 0) {
            repo.saveAndFlush(new DailyActivity(userId, day, seconds));
        }
    }
}
