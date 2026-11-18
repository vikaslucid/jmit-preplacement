package com.jmit.preplacement;

import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.service.CohortService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** The short-lived department cache: reused while fresh, forgotten as soon as invalidate() is called. */
@SpringBootTest(properties = {"app.cohort.cache-seconds=60", "spring.datasource.url=jdbc:h2:mem:cohortcache;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
class CohortCacheTest {

    @Autowired CohortService cohort;
    @Autowired UserRepository users;

    private User student() {
        User u = new User();
        u.setName("Cache " + UUID.randomUUID());
        u.setEmail("cache-" + UUID.randomUUID() + "@test.local");
        u.setPasswordHash("x");
        u.setRole(Role.STUDENT);
        return users.save(u);
    }

    private int total(List<User> pool, String key) {
        return cohort.cohort(pool, null, null, null, null, null, null, null, key).total();
    }

    @Test
    void sharedResultIsReusedUntilInvalidatedAndOnlyForTheDepartmentKey() {
        cohort.invalidate();
        User a = student();
        User b = student();
        assertThat(total(List.of(a), "cache-test")).isEqualTo(1);
        assertThat(total(List.of(a, b), "cache-test")).isEqualTo(1);   // still the saved answer
        assertThat(total(List.of(a, b), null)).isEqualTo(2);           // no key: always fresh
        cohort.invalidate();
        assertThat(total(List.of(a, b), "cache-test")).isEqualTo(2);   // forgotten, so recalculated
    }
}
