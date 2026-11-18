package com.jmit.preplacement;

import com.jmit.preplacement.domain.Difficulty;
import com.jmit.preplacement.service.TopicScoring;
import com.jmit.preplacement.service.TopicScoring.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The lightweight scoring used by the department view must give the same numbers as the original. */
class TopicScoringRowsTest {

    @Test
    void levelsAreWeightedAndUntriedLevelsCountAsZero() {
        Map<Long, Integer> p = TopicScoring.percentsOfRows(List.of(
                new Row(1, Difficulty.BEGINNER, 10, 10),       // 100 %
                new Row(1, Difficulty.INTERMEDIATE, 5, 10)));   // 50 %, ADVANCED not tried
        double expected = Difficulty.BEGINNER.weight() * 1.0 + Difficulty.INTERMEDIATE.weight() * 0.5;
        assertThat(p.get(1L)).isEqualTo((int) Math.round(expected));
    }

    @Test
    void aTopicWithoutLevelsUsesItsOnlyAttempt() {
        Map<Long, Integer> p = TopicScoring.percentsOfRows(List.of(new Row(7, null, 3, 4)));
        assertThat(p.get(7L)).isEqualTo(75);
    }

    @Test
    void zeroTotalIsZeroPercentAndTopicsStaySeparate() {
        Map<Long, Integer> p = TopicScoring.percentsOfRows(List.of(
                new Row(1, null, 0, 0), new Row(2, null, 1, 2)));
        assertThat(p).containsEntry(1L, 0).containsEntry(2L, 50);
    }
}
