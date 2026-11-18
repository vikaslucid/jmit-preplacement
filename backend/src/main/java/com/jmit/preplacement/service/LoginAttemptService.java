package com.jmit.preplacement.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing: after {@link #MAX_FAILURES} wrong passwords for one email, that email is locked
 * for {@link #LOCK} (even the correct password is refused), and the count starts again afterwards.
 *
 * <p>Kept in memory, which is right for one server. If the app is ever run on several servers, move this
 * to a shared store (database or Redis). Unknown emails are counted too, so the lockout does not reveal which
 * emails have accounts.
 */
@Service
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK = Duration.ofMinutes(15);

    private record State(int failures, Instant lastFailure, Instant lockedUntil) { }

    private final ConcurrentHashMap<String, State> states = new ConcurrentHashMap<>();

    /** Throws 429 if this email is currently locked. */
    public void checkAllowed(String key, Instant now) {
        State s = states.get(key);
        if (s != null && s.lockedUntil() != null && now.isBefore(s.lockedUntil())) {
            long minutes = Math.max(1, Duration.between(now, s.lockedUntil()).toMinutes() + 1);
            throw ApiException.tooManyRequests("Too many wrong passwords. Try again in " + minutes + " minutes, or ask your mentor to reset your password.");
        }
    }

    /** Records a wrong password. Returns true if this failure caused the lock. */
    public boolean failed(String key, Instant now) {
        if (states.size() > 5000) {
            states.values().removeIf(v -> now.isAfter(v.lastFailure().plus(LOCK)));
        }
        boolean[] locked = {false};
        states.compute(key, (k, old) -> {
            int n = (old == null || now.isAfter(old.lastFailure().plus(LOCK))) ? 1 : old.failures() + 1;
            if (n >= MAX_FAILURES) {
                locked[0] = true;
                return new State(0, now, now.plus(LOCK));
            }
            return new State(n, now, null);
        });
        return locked[0];
    }

    public void succeeded(String key) {
        states.remove(key);
    }
}
