package com.jmit.preplacement.service;

import com.jmit.preplacement.dto.PlacementDtos.CompanyCount;
import com.jmit.preplacement.dto.PlacementDtos.DeptStats;

import java.math.BigDecimal;
import java.util.*;

/** Pure arithmetic for placement numbers (no database), so it is easy to test. */
public final class PlacementStats {
    private PlacementStats() { }

    /** One recorded offer, reduced to what the numbers need. */
    public record Offer(long studentId, String company, BigDecimal lpa) { }

    public static DeptStats compute(String label, int students, List<Offer> offers) {
        Set<Long> placed = new HashSet<>();
        List<Double> pay = new ArrayList<>();
        Map<String, Integer> byCompany = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Offer o : offers) {
            placed.add(o.studentId());
            if (o.lpa() != null) pay.add(o.lpa().doubleValue());
            byCompany.merge(o.company().trim(), 1, Integer::sum);
        }
        // Each student counts once, at their best offer, so the average is "typical placed student", not "typical offer".
        Map<Long, Double> best = new HashMap<>();
        for (Offer o : offers) {
            if (o.lpa() != null) best.merge(o.studentId(), o.lpa().doubleValue(), Math::max);
        }
        List<Double> bests = new ArrayList<>(best.values());
        Collections.sort(bests);
        Double avg = bests.isEmpty() ? null : round(bests.stream().mapToDouble(d -> d).average().orElse(0));
        Double median = bests.isEmpty() ? null : round(median(bests));
        Double highest = pay.isEmpty() ? null : round(Collections.max(pay));
        int percent = students == 0 ? 0 : (int) Math.round(100.0 * placed.size() / students);
        List<CompanyCount> top = byCompany.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue()).limit(5)
                .map(e -> new CompanyCount(e.getKey(), e.getValue())).toList();
        return new DeptStats(label, students, placed.size(), percent, offers.size(), avg, median, highest, top);
    }

    static double median(List<Double> sorted) {
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
