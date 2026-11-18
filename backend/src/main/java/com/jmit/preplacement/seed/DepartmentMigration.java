package com.jmit.preplacement.seed;

import com.jmit.preplacement.domain.Department;
import com.jmit.preplacement.domain.Track;
import com.jmit.preplacement.repository.DepartmentRepository;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs once, on the first start after upgrading to departments (when the departments table is still empty).
 * It creates the default department "BCA" and moves everything that already exists into it: every student, mentor
 * and HOD, and every technical topic. Non-technical topics stay shared by all departments, and the Admin keeps no
 * department because the Admin works at college level. Later starts see a department and do nothing.
 */
@Component
@Order(2)   // after DataSeeder (order 1), so a fresh install has its topics and Admin first
public class DepartmentMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DepartmentMigration.class);

    /** Technical topics every department needs (not tied to one department), so the migration leaves them shared. */
    private static final java.util.Set<String> SHARED_CODES = java.util.Set.of("ai");

    private final DepartmentRepository departments;
    private final UserRepository users;
    private final TopicRepository topics;

    public DepartmentMigration(DepartmentRepository departments, UserRepository users, TopicRepository topics) {
        this.departments = departments;
        this.users = users;
        this.topics = topics;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (departments.count() > 0) {
            return;
        }
        Department bca = departments.save(new Department("BCA", "Bachelor of Computer Applications"));
        int moved = 0;
        for (var u : users.findAll()) {
            if (u.isHead() || u.getDepartment() != null) continue;    // the Admin stays at college level
            u.setDepartment(bca);
            moved++;
        }
        int topicCount = 0;
        for (var t : topics.findAll()) {
            if (t.getTrack() == Track.TECHNICAL && t.getDepartment() == null && !t.isExamPrep() && !SHARED_CODES.contains(t.getCode())) {
                t.setDepartment(bca);
                topicCount++;
            }
        }
        log.info("Created department BCA and moved {} people and {} technical topics into it", moved, topicCount);
    }
}
