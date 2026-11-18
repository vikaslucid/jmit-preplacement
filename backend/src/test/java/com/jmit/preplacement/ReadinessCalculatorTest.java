package com.jmit.preplacement;

import com.jmit.preplacement.domain.Band;
import com.jmit.preplacement.service.ReadinessCalculator;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Pure unit tests for the scoring rules. No Spring, no database. */
class ReadinessCalculatorTest {

    private final ReadinessCalculator calc = new ReadinessCalculator(0.6, 40, 70);

    @Test
    void untriedTopicsCountAsZero() {
        // 75 and 50 tried, two topics not tried: (75 + 50 + 0 + 0) / 4 = 31.25 -> 31
        assertThat(calc.average(Arrays.asList(75, 50, null, null))).isEqualTo(31);
    }

    @Test
    void emptyListIsZero() {
        assertThat(calc.average(List.of())).isEqualTo(0);
    }

    @Test
    void readinessWeightsTechnicalAt60Percent() {
        // 0.6 * 80 + 0.4 * 50 = 68
        assertThat(calc.readiness(80, 50)).isEqualTo(68);
        assertThat(calc.readiness(100, 100)).isEqualTo(100);
        assertThat(calc.readiness(0, 0)).isEqualTo(0);
    }

    @Test
    void bandsUseTheCutoffs() {
        assertThat(calc.band(39)).isEqualTo(Band.GETTING_STARTED);
        assertThat(calc.band(40)).isEqualTo(Band.BUILDING);
        assertThat(calc.band(69)).isEqualTo(Band.BUILDING);
        assertThat(calc.band(70)).isEqualTo(Band.INTERVIEW_READY);
    }

    @Test
    void weightsAreConfigurable() {
        ReadinessCalculator half = new ReadinessCalculator(0.5, 40, 70);
        assertThat(half.readiness(80, 40)).isEqualTo(60);
    }
}
