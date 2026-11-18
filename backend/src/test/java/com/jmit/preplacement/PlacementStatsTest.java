package com.jmit.preplacement;

import com.jmit.preplacement.dto.PlacementDtos.DeptStats;
import com.jmit.preplacement.service.PlacementStats;
import com.jmit.preplacement.service.PlacementStats.Offer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlacementStatsTest {

    private static Offer o(long s, String c, String lpa) {
        return new Offer(s, c, lpa == null ? null : new BigDecimal(lpa));
    }

    @Test
    void countsEachStudentOnceAndUsesBestOfferForAverageAndMedian() {
        DeptStats s = PlacementStats.compute("BCA", 10, List.of(
                o(1, "Infosys", "3.5"), o(1, "TCS", "4.0"),      // student 1: two offers, best 4.0
                o(2, "TCS", "6.0"), o(3, "Wipro", null)));       // student 3: no figure yet
        assertThat(s.students()).isEqualTo(10);
        assertThat(s.placedStudents()).isEqualTo(3);
        assertThat(s.placementPercent()).isEqualTo(30);
        assertThat(s.offers()).isEqualTo(4);
        assertThat(s.averageLpa()).isEqualTo(5.0);               // (4.0 + 6.0) / 2
        assertThat(s.medianLpa()).isEqualTo(5.0);
        assertThat(s.highestLpa()).isEqualTo(6.0);
        assertThat(s.topCompanies().get(0).company()).isEqualToIgnoringCase("TCS");
        assertThat(s.topCompanies().get(0).offers()).isEqualTo(2);
    }

    @Test
    void emptyDepartmentGivesZerosAndNoFigures() {
        DeptStats s = PlacementStats.compute("BBA", 0, List.of());
        assertThat(s.placementPercent()).isZero();
        assertThat(s.averageLpa()).isNull();
        assertThat(s.highestLpa()).isNull();
    }
}
