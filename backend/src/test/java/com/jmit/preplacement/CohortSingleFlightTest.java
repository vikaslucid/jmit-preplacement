package com.jmit.preplacement;

import com.jmit.preplacement.domain.Role;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.AttemptRepository;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.service.CohortService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.service.ReadinessCalculator;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * When the cached department numbers have expired and many requests arrive together, only one of them should
 * recompute; the rest wait for its answer. Without this, every waiting request repeats the same expensive query
 * (a "cache stampede"), which is what made the department view slow under concurrency in the load benchmark.
 *
 * <p>The database call is slowed down on purpose (200 ms) so that the threads genuinely overlap.
 */
@SpringBootTest(properties = {"app.cohort.cache-seconds=60", "spring.datasource.url=jdbc:h2:mem:cohortsingleflight;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
class CohortSingleFlightTest {

    @Autowired UserRepository users;
    @Autowired AttemptRepository realAttempts;
    @Autowired TopicRepository topics;
    @Autowired ReadinessCalculator calc;

    @Test
    void concurrentRequestsAfterExpiryRecomputeOnlyOnce() throws Exception {
        User u = new User();
        u.setName("Single flight");
        u.setEmail("sf-" + UUID.randomUUID() + "@test.local");
        u.setPasswordHash("x");
        u.setRole(Role.STUDENT);
        users.save(u);
        List<User> pool = List.of(u);

        // A wrapper around the real repository that counts the expensive query and slows it by 200 ms, so that
        // threads that start together genuinely overlap. The service under test is built by hand around it.
        java.util.concurrent.atomic.AtomicInteger queries = new java.util.concurrent.atomic.AtomicInteger();
        AttemptRepository slow = (AttemptRepository) java.lang.reflect.Proxy.newProxyInstance(
                AttemptRepository.class.getClassLoader(), new Class<?>[]{AttemptRepository.class}, (proxy, m, args) -> {
                    if (m.getName().equals("findLatestScoredRowsForUsers")) {
                        queries.incrementAndGet();
                        Thread.sleep(200);
                    }
                    try {
                        return m.invoke(realAttempts, args);
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        CohortService cohort = new CohortService(users, topics, slow, calc, 60);

        int threads = 8;
        ExecutorService ex = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new java.util.ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(ex.submit(() -> {
                go.await();
                return cohort.cohort(pool, null, null, null, null, null, null, null, "single-flight").total();
            }));
        }
        go.countDown();
        for (Future<Integer> f : results) assertThat(f.get(10, TimeUnit.SECONDS)).isEqualTo(1);
        ex.shutdown();

        assertThat(queries.get()).as("expensive queries for 8 simultaneous requests").isEqualTo(1);
    }
}
