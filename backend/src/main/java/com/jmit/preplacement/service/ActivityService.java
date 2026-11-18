package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.dto.ActivityDtos.ActivityView;
import com.jmit.preplacement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Records how much time people spend in the app and when they last logged in.
 *
 * <p>The open app sends a small "ping" about once a minute, but only while the page is visible and the person has
 * touched it in the last few minutes. The server does the arithmetic: each ping adds the time since the previous
 * ping, but only if that gap is at most {@link #MAX_GAP}. A longer gap means the app was closed or idle, so nothing
 * is added. Using the server's clock means a browser cannot invent hours, and two open tabs do not count twice.
 */
@Service
public class ActivityService {

    /** A little more than the 60-second ping interval, to allow for a slow network. */
    static final Duration MAX_GAP = Duration.ofSeconds(90);

    /** Days are counted in India time, because that is where the students are. */
    public static final java.time.ZoneId DAY_ZONE = java.time.ZoneId.of("Asia/Kolkata");

    private final UserRepository users;
    private final DailyActivityWriter daily;
    private final org.springframework.transaction.support.TransactionTemplate tx;

    public ActivityService(UserRepository users, DailyActivityWriter daily,
                           org.springframework.transaction.PlatformTransactionManager txManager) {
        this.users = users;
        this.daily = daily;
        this.tx = new org.springframework.transaction.support.TransactionTemplate(txManager);
    }

    /** Called by AuthService when someone logs in or registers (inside its transaction). */
    public static void recordLogin(User u, Instant now) {
        u.setLastLoginAt(now);
        u.setLastActiveAt(now);
        u.setLoginCount(u.getLoginCount() + 1);
    }

    /**
     * Not @Transactional on purpose. The user row is updated and committed first, which gives its database connection
     * back; only then is the per-day counter written in its own transaction. Holding one connection while asking for a
     * second made a burst of simultaneous pings wait on each other until the pool timed out (found by the load test).
     */
    public void ping(Long userId, Instant now) {
        Integer added = tx.execute(status -> {
            // Locked row: two pings at once must not both read the same total and lose one update.
            User u = users.findByIdForUpdate(userId).orElseThrow(() -> ApiException.notFound("User not found"));
            Instant last = u.getLastActiveAt();
            int seconds = 0;
            if (last != null) {
                Duration gap = Duration.between(last, now);
                if (!gap.isNegative() && gap.compareTo(MAX_GAP) <= 0) {
                    u.setActiveSeconds(u.getActiveSeconds() + gap.getSeconds());
                    seconds = (int) gap.getSeconds();
                }
            }
            u.setLastActiveAt(now);
            return seconds;
        });
        if (added != null && added > 0) {
            recordDaily(userId, now, added);
        }
    }

    /** Best effort: a failure here must never break the ping, the totals above are the source of truth. */
    private void recordDaily(Long userId, Instant now, int seconds) {
        java.time.LocalDate day = now.atZone(DAY_ZONE).toLocalDate();
        try {
            daily.add(userId, day, seconds);
        } catch (org.springframework.dao.DataIntegrityViolationException raced) {
            try {
                daily.add(userId, day, seconds);   // the other ping created the row; now we just add to it
            } catch (RuntimeException ignored) {
                // give up quietly
            }
        } catch (RuntimeException ignored) {
            // give up quietly
        }
    }

    @Transactional(readOnly = true)
    public ActivityView activity(Long userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        return new ActivityView(u.getLastLoginAt(), u.getLastActiveAt(), u.getLoginCount(), minutes(u));
    }

    public static int minutes(User u) {
        return (int) (u.getActiveSeconds() / 60);
    }
}
