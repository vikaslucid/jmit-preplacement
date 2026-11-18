package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Track;
import com.jmit.preplacement.dto.ProgressDtos.Badge;
import com.jmit.preplacement.dto.ProgressDtos.Rewards;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * Pure maths for streaks, points, level and badges (no database, no Spring), so it is easy to test.
 * A day counts for the streak when the student finished at least one quiz that day (India time).
 */
public final class RewardsCalculator {

    public static final int WEEKLY_GOAL = 3;
    public static final int XP_PER_LEVEL = 100;

    private RewardsCalculator() { }

    /** One finished quiz, reduced to what the rewards need. */
    public record Row(Instant takenAt, int score, int total, boolean scored, Track track, Long topicId) { }

    public static Rewards compute(List<Row> rows, LocalDate today, int readiness) {
        TreeSet<LocalDate> days = new TreeSet<>();
        for (Row r : rows) {
            days.add(r.takenAt().atZone(ActivityService.DAY_ZONE).toLocalDate());
        }

        boolean today_ = days.contains(today);
        LocalDate cursor = today_ ? today : today.minusDays(1);   // a streak survives until the day is over
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        int longest = 0, run = 0;
        LocalDate prev = null;
        for (LocalDate d : days) {
            run = prev != null && prev.plusDays(1).equals(d) ? run + 1 : 1;
            longest = Math.max(longest, run);
            prev = d;
        }

        LocalDate monday = today.with(DayOfWeek.MONDAY);
        int week = 0, xp = 0, bestPercent = 0;
        Set<Long> topicsTried = new HashSet<>();
        Set<Track> tracks = new HashSet<>();
        for (Row r : rows) {
            if (!r.takenAt().atZone(ActivityService.DAY_ZONE).toLocalDate().isBefore(monday)) {
                week++;
            }
            xp += 10 + r.score();                                  // 10 for finishing, 1 per correct answer
            topicsTried.add(r.topicId());
            tracks.add(r.track());
            if (r.scored() && r.total() > 0) {
                bestPercent = Math.max(bestPercent, Math.round(100f * r.score() / r.total()));
            }
        }

        List<Badge> badges = List.of(
                new Badge("first", "First step", "Finish your first quiz", !rows.isEmpty()),
                new Badge("five", "On a roll", "Finish 5 quizzes", rows.size() >= 5),
                new Badge("explorer", "Explorer", "Try 5 different topics", topicsTried.size() >= 5),
                new Badge("both", "All-rounder", "Practise a technical and a non-technical topic",
                        tracks.contains(Track.TECHNICAL) && tracks.contains(Track.SOFT_SKILLS)),
                new Badge("streak3", "3-day streak", "Practise 3 days in a row", longest >= 3),
                new Badge("streak7", "7-day streak", "Practise 7 days in a row", longest >= 7),
                new Badge("ace", "Ace", "Score 90% or more in a level test", bestPercent >= 90),
                new Badge("ready", "Placement ready", "Reach a readiness score of 70", readiness >= 70));

        return new Rewards(streak, longest, today_, week, WEEKLY_GOAL, xp, 1 + xp / XP_PER_LEVEL,
                xp % XP_PER_LEVEL, XP_PER_LEVEL, badges);
    }
}
