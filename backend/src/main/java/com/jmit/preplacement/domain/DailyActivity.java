package com.jmit.preplacement.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Seconds a person spent in the app on one calendar day (India time). One row per person per day. */
@Entity
@Table(name = "daily_activity",
        uniqueConstraints = @UniqueConstraint(name = "uk_daily_user_day", columnNames = {"user_id", "activity_day"}))
public class DailyActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Not called "day": that is a reserved word in some databases. */
    @Column(name = "activity_day", nullable = false)
    private LocalDate day;

    @Column(nullable = false)
    private int seconds;

    protected DailyActivity() { }

    public DailyActivity(Long userId, LocalDate day, int seconds) {
        this.userId = userId;
        this.day = day;
        this.seconds = seconds;
    }

    public LocalDate getDay() { return day; }
    public int getSeconds() { return seconds; }
}
