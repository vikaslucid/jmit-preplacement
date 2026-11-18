package com.jmit.preplacement.dto;

import java.time.Instant;

/** A person's own usage numbers (shown on the Account page). */
public final class ActivityDtos {
    private ActivityDtos() { }

    public record ActivityView(Instant lastLoginAt, Instant lastActiveAt, int loginCount, int minutesSpent) { }
}
