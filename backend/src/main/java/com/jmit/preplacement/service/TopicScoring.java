package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Attempt;
import com.jmit.preplacement.domain.Difficulty;

import java.util.*;

/**
 * Turns "the latest scored attempt for each (topic, level)" into one percentage per topic.
 * <ul>
 *   <li>A topic without levels: the percentage of its latest attempt.</li>
 *   <li>A topic with levels: a weighted mix of the latest percentage at each level
 *       (see {@link Difficulty#weight()}). A level the student has not tried counts as 0, so the
 *       score honestly reflects how much of the topic has been covered.</li>
 * </ul>
 * Pure functions, no database access, so it is easy to unit-test.
 */
public final class TopicScoring {
    private TopicScoring() { }

    /** topicId -> percent (0-100). Topics with no scored attempt are absent from the map. */
    public static Map<Long, Integer> percents(Collection<Attempt> latestScored) {
        Map<Long, List<Attempt>> byTopic = new HashMap<>();
        for (Attempt a : latestScored) {
            byTopic.computeIfAbsent(a.getTopic().getId(), k -> new ArrayList<>()).add(a);
        }
        Map<Long, Integer> result = new HashMap<>();
        byTopic.forEach((topicId, list) -> result.put(topicId, topicPercent(list)));
        return result;
    }

    /** One latest scored attempt as plain numbers (see AttemptRepository.findLatestScoredRowsForAll). */
    public record Row(long topicId, Difficulty difficulty, int score, int total) {
        int percent() { return total == 0 ? 0 : (int) Math.round(100.0 * score / total); }
    }

    /** Same result as {@link #percents(Collection)}, from plain rows. topicId -> percent. */
    public static Map<Long, Integer> percentsOfRows(Collection<Row> rows) {
        Map<Long, List<Row>> byTopic = new HashMap<>();
        for (Row r : rows) {
            byTopic.computeIfAbsent(r.topicId(), k -> new ArrayList<>()).add(r);
        }
        Map<Long, Integer> result = new HashMap<>();
        byTopic.forEach((topicId, list) -> {
            Map<Difficulty, Integer> levels = new EnumMap<>(Difficulty.class);
            for (Row r : list) {
                if (r.difficulty() != null) {
                    levels.put(r.difficulty(), r.percent());
                }
            }
            if (levels.isEmpty()) {
                result.put(topicId, list.get(0).percent());
            } else {
                double sum = 0;
                for (Difficulty d : Difficulty.values()) {
                    sum += d.weight() * levels.getOrDefault(d, 0) / 100.0;
                }
                result.put(topicId, (int) Math.round(sum));
            }
        });
        return result;
    }

    /** Latest percent per level for one topic's attempts (levels never tried are absent). */
    public static Map<Difficulty, Integer> perLevel(Collection<Attempt> topicAttempts) {
        Map<Difficulty, Integer> map = new EnumMap<>(Difficulty.class);
        for (Attempt a : topicAttempts) {
            if (a.getDifficulty() != null) {
                map.put(a.getDifficulty(), a.percent());
            }
        }
        return map;
    }

    static int topicPercent(List<Attempt> topicAttempts) {
        Map<Difficulty, Integer> levels = perLevel(topicAttempts);
        if (levels.isEmpty()) {
            return topicAttempts.get(0).percent();
        }
        double sum = 0;
        for (Difficulty d : Difficulty.values()) {
            sum += d.weight() * levels.getOrDefault(d, 0) / 100.0;
        }
        return (int) Math.round(sum);
    }
}
