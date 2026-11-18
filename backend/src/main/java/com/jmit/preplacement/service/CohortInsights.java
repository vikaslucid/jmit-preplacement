package com.jmit.preplacement.service;

import com.jmit.preplacement.dto.CohortDtos.Attention;
import com.jmit.preplacement.dto.CohortDtos.Insights;
import com.jmit.preplacement.dto.CohortDtos.StudentRow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure summary maths for the mentor and Admin dashboards (no database, no Spring), so it is easy to test.
 * It looks at every student in the group, not only the page of the table that is on screen.
 */
public final class CohortInsights {

    /** How many students the "Needs attention" list shows. */
    public static final int ATTENTION_LIMIT = 6;

    private CohortInsights() { }

    public static Insights compute(List<StudentRow> rows) {
        int n = rows.size(), sum = 0, ready = 0, inactive7 = 0, never = 0, notStarted = 0;
        int[] buckets = new int[5];
        List<Attention> flagged = new ArrayList<>();
        for (StudentRow r : rows) {
            sum += r.readiness();
            buckets[Math.min(4, r.readiness() / 20)]++;
            if (r.band() == com.jmit.preplacement.domain.Band.INTERVIEW_READY) ready++;
            boolean neverLoggedIn = r.inactiveDays() == null;
            boolean inactive = !neverLoggedIn && r.inactiveDays() >= 7;
            if (neverLoggedIn) never++;
            if (inactive) inactive7++;
            if (r.topicsTried() == 0) notStarted++;

            if (neverLoggedIn) {
                flagged.add(new Attention(r.id(), r.name(), "Has never logged in", 3, r.readiness()));
            } else if (inactive && r.inactiveDays() >= 14) {
                flagged.add(new Attention(r.id(), r.name(), "Not active for " + r.inactiveDays() + " days", 3, r.readiness()));
            } else if (inactive) {
                flagged.add(new Attention(r.id(), r.name(), "Not active for " + r.inactiveDays() + " days", 2, r.readiness()));
            } else if (r.topicsTried() == 0) {
                flagged.add(new Attention(r.id(), r.name(), "Logged in but has not tried a quiz", 2, r.readiness()));
            } else if (r.readiness() < 40) {
                flagged.add(new Attention(r.id(), r.name(), "Readiness is only " + r.readiness(), 1, r.readiness()));
            }
        }
        flagged.sort(Comparator.comparingInt(Attention::severity).reversed()
                .thenComparingInt(Attention::readiness).thenComparing(Attention::name, String.CASE_INSENSITIVE_ORDER));
        List<Attention> top = flagged.size() > ATTENTION_LIMIT ? new ArrayList<>(flagged.subList(0, ATTENTION_LIMIT)) : flagged;
        return new Insights(n, n == 0 ? 0 : Math.round((float) sum / n), ready, inactive7, never, notStarted, buckets, top);
    }
}
