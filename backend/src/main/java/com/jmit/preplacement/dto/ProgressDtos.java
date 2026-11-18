package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Band;
import com.jmit.preplacement.domain.Track;

import java.time.Instant;
import java.util.List;

/** What a student sees on their dashboard. */
public final class ProgressDtos {
    private ProgressDtos() { }

    /** latestPercent is null when the student has not tried the topic yet. */
    public record TopicProgress(Long topicId, String code, String name, Track track, Integer latestPercent,
                                boolean examPrep) { }

    public record AttemptSummary(Long id, String topicCode, String topicName, int score, int total, Instant takenAt,
                                 String level, String section, boolean scored) { }

    public record DashboardResponse(int readiness, Band band, int technicalPercent, int softSkillsPercent,
                                    String nextSuggestedTopicCode, List<TopicProgress> topics,
                                    List<AttemptSummary> recentAttempts, Rewards rewards) { }

    /** One achievement. earned=false shows it greyed out so students can see what to aim for. */
    public record Badge(String code, String name, String description, boolean earned) { }

    /**
     * The motivation side of the dashboard: a daily practice streak, a weekly goal, points and level, and badges.
     * Everything is worked out from the student's own attempts, so nothing extra is stored.
     */
    public record Rewards(int streakDays, int longestStreak, boolean practisedToday, int weekAttempts, int weeklyGoal,
                          int xp, int level, int xpIntoLevel, int xpForNextLevel, List<Badge> badges) { }
}
