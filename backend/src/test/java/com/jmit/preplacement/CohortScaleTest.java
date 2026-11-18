package com.jmit.preplacement;

import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.CohortDtos.CohortResponse;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.service.CohortService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A rough scale check, not a benchmark: 3,000 students, each with 72 scored attempts (an old and a new one for every
 * topic and level), then the department view and one mentor's view must still answer in a few seconds.
 * It uses its own in-memory database so it cannot disturb the other tests.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:scaletest;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class CohortScaleTest {

    @Autowired UserRepository users;
    @Autowired CohortService cohort;
    @Autowired JdbcTemplate jdbc;

    @Test
    void departmentAndMentorViewsStayFastWithThousandsOfStudents() {
        User mentor = users.findByRole(Role.FACULTY).get(0);
        List<User> batch = new ArrayList<>();
        for (int i = 0; i < 3000; i++) {
            User u = new User();
            u.setName("Student " + i);
            u.setEmail("scale" + i + "@test.local");
            u.setPasswordHash("x");
            u.setRole(Role.STUDENT);
            u.setBatch("BCA-2026");
            u.setMentor(i < 40 ? mentor : null);
            batch.add(u);
        }
        users.saveAll(batch);
        List<Long> topicIds = jdbc.queryForList("select id from topics", Long.class);
        String[] levels = {"BEGINNER", "INTERMEDIATE", "ADVANCED"};
        List<Object[]> rows = new ArrayList<>();
        Timestamp now = Timestamp.from(Instant.now());
        for (User u : batch) {
            for (Long t : topicIds) {
                for (String level : levels) {
                    for (int round = 0; round < 2; round++) {
                        rows.add(new Object[]{u.getId(), t, 5 + round * 3, 15, "0", now, level, 1});
                    }
                }
            }
        }
        jdbc.batchUpdate("insert into attempts (user_id, topic_id, score, total, answers, taken_at, difficulty, scored) "
                + "values (?,?,?,?,?,?,?,?)", rows);

        long t0 = System.nanoTime();
        CohortResponse dept = cohort.cohort(batch, null, null, null);
        long deptMs = (System.nanoTime() - t0) / 1_000_000;

        List<User> mine = batch.subList(0, 40);
        long t1 = System.nanoTime();
        CohortResponse small = cohort.cohort(mine, null, null, null);
        long mentorMs = (System.nanoTime() - t1) / 1_000_000;

        System.out.println("SCALE department(3000)=" + deptMs + " ms, mentor(40)=" + mentorMs
                + " ms, attempts=" + rows.size());
        assertThat(dept.students()).hasSize(3000);
        assertThat(small.students()).hasSize(40);
        assertThat(deptMs).isLessThan(8000);
        assertThat(mentorMs).isLessThan(2000);
    }
}
