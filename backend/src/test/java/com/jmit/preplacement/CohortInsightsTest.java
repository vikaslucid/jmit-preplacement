package com.jmit.preplacement;

import com.jmit.preplacement.domain.Band;
import com.jmit.preplacement.dto.CohortDtos.Insights;
import com.jmit.preplacement.dto.CohortDtos.StudentRow;
import com.jmit.preplacement.service.CohortInsights;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CohortInsightsTest {

    private static StudentRow s(long id, String name, int readiness, Band band, int topics, Integer inactiveDays) {
        return new StudentRow(id, name, name + "@x", null, readiness, readiness, readiness, band, topics,
                null, null, null, null, 0, 0, inactiveDays);
    }

    @Test
    void anEmptyGroupIsAllZeros() {
        Insights i = CohortInsights.compute(List.of());
        assertThat(i.students()).isZero();
        assertThat(i.averageReadiness()).isZero();
        assertThat(i.attention()).isEmpty();
    }

    @Test
    void countsBucketsAndAverageDescribeTheWholeGroup() {
        Insights i = CohortInsights.compute(List.of(
                s(1, "A", 95, Band.INTERVIEW_READY, 8, 1),
                s(2, "B", 100, Band.INTERVIEW_READY, 8, 0),
                s(3, "C", 55, Band.BUILDING, 4, 2),
                s(4, "D", 10, Band.GETTING_STARTED, 1, 3)));
        assertThat(i.students()).isEqualTo(4);
        assertThat(i.averageReadiness()).isEqualTo(65);          // (95+100+55+10)/4 = 65
        assertThat(i.interviewReady()).isEqualTo(2);
        assertThat(i.readinessBuckets()).containsExactly(1, 0, 1, 0, 2);
    }

    @Test
    void attentionListIsMostUrgentFirstAndCapped() {
        List<StudentRow> rows = new ArrayList<>();
        rows.add(s(1, "Never", 0, Band.GETTING_STARTED, 0, null));         // never logged in: severity 3
        rows.add(s(2, "Gone", 30, Band.GETTING_STARTED, 2, 20));           // 20 days away: severity 3
        rows.add(s(3, "Week", 60, Band.BUILDING, 3, 8));                   // 8 days away: severity 2
        rows.add(s(4, "Idle", 0, Band.GETTING_STARTED, 0, 1));             // logged in, no quiz: severity 2
        rows.add(s(5, "Weak", 25, Band.GETTING_STARTED, 2, 1));            // low readiness: severity 1
        rows.add(s(6, "Fine", 90, Band.INTERVIEW_READY, 8, 0));            // nothing to flag
        for (int k = 0; k < 10; k++) rows.add(s(10 + k, "Extra" + k, 5, Band.GETTING_STARTED, 1, 1));
        Insights i = CohortInsights.compute(rows);
        assertThat(i.neverLoggedIn()).isEqualTo(1);
        assertThat(i.inactive7()).isEqualTo(2);
        assertThat(i.notStarted()).isEqualTo(2);
        assertThat(i.attention()).hasSize(CohortInsights.ATTENTION_LIMIT);
        assertThat(i.attention().get(0).severity()).isEqualTo(3);
        assertThat(i.attention()).noneMatch(a -> a.name().equals("Fine"));
        assertThat(i.attention().get(0).name()).isEqualTo("Never");       // same severity: lower readiness first
    }
}
