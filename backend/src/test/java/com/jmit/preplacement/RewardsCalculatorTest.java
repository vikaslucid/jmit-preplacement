package com.jmit.preplacement;

import com.jmit.preplacement.domain.Track;
import com.jmit.preplacement.dto.ProgressDtos.Rewards;
import com.jmit.preplacement.service.ActivityService;
import com.jmit.preplacement.service.RewardsCalculator;
import com.jmit.preplacement.service.RewardsCalculator.Row;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RewardsCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 18);   // a Wednesday

    private static Row on(LocalDate day, int score, int total, Track track, long topic) {
        return new Row(day.atTime(12, 0).atZone(ActivityService.DAY_ZONE).toInstant(), score, total, true, track, topic);
    }

    private static boolean earned(Rewards r, String code) {
        return r.badges().stream().filter(b -> b.code().equals(code)).findFirst().orElseThrow().earned();
    }

    @Test
    void aStudentWithNoAttemptsHasNothingYet() {
        Rewards r = RewardsCalculator.compute(List.of(), TODAY, 0);
        assertThat(r.streakDays()).isZero();
        assertThat(r.xp()).isZero();
        assertThat(r.level()).isEqualTo(1);
        assertThat(r.badges()).noneMatch(b -> b.earned());
    }

    @Test
    void streakCountsConsecutiveDaysAndSurvivesUntilTheDayIsOver() {
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i <= 3; i++) rows.add(on(TODAY.minusDays(i), 5, 10, Track.TECHNICAL, 1));   // yesterday and two before
        Rewards r = RewardsCalculator.compute(rows, TODAY, 40);
        assertThat(r.streakDays()).isEqualTo(3);          // not practised today yet, but the streak is still alive
        assertThat(r.practisedToday()).isFalse();
        rows.add(on(TODAY, 5, 10, Track.TECHNICAL, 1));
        assertThat(RewardsCalculator.compute(rows, TODAY, 40).streakDays()).isEqualTo(4);
    }

    @Test
    void aMissedDayBreaksTheStreakButTheLongestIsKept() {
        List<Row> rows = new ArrayList<>();
        for (int i = 5; i <= 8; i++) rows.add(on(TODAY.minusDays(i), 5, 10, Track.TECHNICAL, 1));   // four days in a row, long ago
        rows.add(on(TODAY, 5, 10, Track.TECHNICAL, 1));
        Rewards r = RewardsCalculator.compute(rows, TODAY, 40);
        assertThat(r.streakDays()).isEqualTo(1);
        assertThat(r.longestStreak()).isEqualTo(4);
        assertThat(earned(r, "streak3")).isTrue();
        assertThat(earned(r, "streak7")).isFalse();
    }

    @Test
    void pointsLevelWeeklyGoalAndBadgesAddUp() {
        List<Row> rows = List.of(
                on(TODAY, 9, 10, Track.TECHNICAL, 1),
                on(TODAY, 8, 10, Track.SOFT_SKILLS, 2),
                on(TODAY.minusDays(30), 10, 10, Track.TECHNICAL, 3));      // last month: not this week
        Rewards r = RewardsCalculator.compute(rows, TODAY, 75);
        assertThat(r.xp()).isEqualTo(10 + 9 + 10 + 8 + 10 + 10);   // 10 per quiz plus one per correct answer = 57
        assertThat(r.level()).isEqualTo(1);
        assertThat(r.weekAttempts()).isEqualTo(2);
        assertThat(earned(r, "first")).isTrue();
        assertThat(earned(r, "both")).isTrue();
        assertThat(earned(r, "ace")).isTrue();
        assertThat(earned(r, "ready")).isTrue();
        assertThat(earned(r, "five")).isFalse();
    }
}
