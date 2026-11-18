package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Band;

import java.util.Collection;

/**
 * The scoring rules in one plain class, so they are easy to read and to unit test.
 * Technical and non-technical averages count topics a student has not tried as 0.
 * Readiness = techWeight x technical + (1 - techWeight) x non-technical.
 */
public class ReadinessCalculator {

    private final double techWeight;
    private final int buildingCutoff;
    private final int readyCutoff;

    public ReadinessCalculator(double techWeight, int buildingCutoff, int readyCutoff) {
        this.techWeight = techWeight;
        this.buildingCutoff = buildingCutoff;
        this.readyCutoff = readyCutoff;
    }

    /** Average of the latest percentages for one track. A null entry means "not tried" and counts as 0. */
    public int average(Collection<Integer> latestPercentsOrNull) {
        if (latestPercentsOrNull.isEmpty()) {
            return 0;
        }
        int sum = 0;
        for (Integer p : latestPercentsOrNull) {
            sum += (p == null ? 0 : p);
        }
        return (int) Math.round((double) sum / latestPercentsOrNull.size());
    }

    public int readiness(int technicalPercent, int softSkillsPercent) {
        return (int) Math.round(techWeight * technicalPercent + (1 - techWeight) * softSkillsPercent);
    }

    public Band band(int readiness) {
        if (readiness >= readyCutoff) {
            return Band.INTERVIEW_READY;
        }
        if (readiness >= buildingCutoff) {
            return Band.BUILDING;
        }
        return Band.GETTING_STARTED;
    }
}
