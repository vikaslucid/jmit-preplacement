package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.*;
import com.jmit.preplacement.dto.CohortDtos.*;
import com.jmit.preplacement.repository.AttemptRepository;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * The mentor and HOD view: the latest scores, band counts and weakest topics of a chosen group of students.
 * Fine for a department-sized pilot (hundreds of students). For thousands, move the grouping into SQL.
 */
@Service
@Transactional(readOnly = true)
public class CohortService {

    /** Groups up to this size are loaded with an id filter; larger ones with one query for everybody. */
    static final int SMALL_GROUP = 300;

    private final UserRepository users;
    private final TopicRepository topics;
    private final AttemptRepository attempts;
    private final ReadinessCalculator calc;

    /** How long the whole-department numbers may be reused (0 = never). Set in production only. */
    private final long cacheMillis;
    private record Computed(List<StudentRow> rows, Map<Band, Long> counts, List<TopicAverage> averages,
                            List<Topic> topics) { }
    private record Cached(long at, Computed value) { }
    private final java.util.concurrent.ConcurrentHashMap<String, Cached> cache = new java.util.concurrent.ConcurrentHashMap<>();
    /** One lock object per cache key, so only one thread recomputes a given department at a time. */
    private final java.util.concurrent.ConcurrentHashMap<String, Object> locks = new java.util.concurrent.ConcurrentHashMap<>();

    public CohortService(UserRepository users, TopicRepository topics, AttemptRepository attempts,
                         ReadinessCalculator calc,
                         @org.springframework.beans.factory.annotation.Value("${app.cohort.cache-seconds:0}") long cacheSeconds) {
        this.cacheMillis = Math.max(0, cacheSeconds) * 1000;
        this.users = users;
        this.topics = topics;
        this.attempts = attempts;
        this.calc = calc;
    }

    /**
     * @param pool       the students to include: a mentor's own mentees, or the whole department for the HOD
     * @param bandFilter optional band name to show in the student list, e.g. BUILDING
     * @param batch      optional batch label, e.g. "BCA-2023"
     * @param sort       readiness_desc (default), readiness_asc or name
     */
    public CohortResponse cohort(List<User> pool, String bandFilter, String batch, String sort) {
        return cohort(pool, bandFilter, batch, sort, null, null, null, null, null);
    }

    /** Forget the saved department numbers. Called whenever people, mentors or approvals change. */
    public void invalidate() {
        cache.clear();
    }

    /** Largest page a caller may ask for. */
    static final int MAX_PAGE_SIZE = 200;

    /**
     * Same as above, plus a search box (name or email contains the text) and paging.
     * size null means "everyone" (CSV export, tests); otherwise page is 0-based and size is limited to 200.
     * Band counts and weakest topics always describe the whole group, not just the page.
     */
    public CohortResponse cohort(List<User> pool, String bandFilter, String batch, String sort,
                                 String search, String inactive, Integer page, Integer size, String cacheKey) {
        Band wantedBand = parseBand(bandFilter);
        String sortKey = sort == null || sort.isBlank() ? "readiness_desc" : sort;
        if (!List.of("readiness_desc", "readiness_asc", "name").contains(sortKey)) {
            throw ApiException.badRequest("sort must be readiness_desc, readiness_asc or name.");
        }

        List<User> students = pool.stream()
                .filter(u -> batch == null || batch.isBlank() || batch.equalsIgnoreCase(u.getBatch()))
                .toList();
        Computed comp;
        if (cacheKey != null && cacheMillis > 0) {
            String key = cacheKey + "|" + (batch == null ? "" : batch.trim().toLowerCase(Locale.ROOT));
            Cached hit = cache.get(key);
            long nowMs = System.currentTimeMillis();
            if (hit != null && nowMs - hit.at() < cacheMillis) {
                comp = hit.value();
            } else {
                // One request recomputes; the others that arrive while it works wait for its answer instead of
                // all recomputing the same department at once (the stampede when a cached entry expires).
                synchronized (locks.computeIfAbsent(key, k -> new Object())) {
                    Cached again = cache.get(key);
                    long checkedAt = System.currentTimeMillis();
                    if (again != null && checkedAt - again.at() < cacheMillis) {
                        comp = again.value();
                    } else {
                        comp = compute(students);
                        cache.put(key, new Cached(System.currentTimeMillis(), comp));
                    }
                }
            }
        } else {
            comp = compute(students);
        }
        List<StudentRow> rows = comp.rows();
        Map<Band, Long> counts = comp.counts();
        List<TopicAverage> averages = comp.averages();
        List<Topic> allTopics = comp.topics();

        List<StudentRow> shown = new ArrayList<>(
                rows.stream().filter(r -> wantedBand == null || r.band() == wantedBand).toList());
        Comparator<StudentRow> byName = Comparator.comparing(StudentRow::name, String.CASE_INSENSITIVE_ORDER);
        switch (sortKey) {
            case "readiness_asc" -> shown.sort(Comparator.comparingInt(StudentRow::readiness).thenComparing(byName));
            case "name" -> shown.sort(byName);
            default -> shown.sort(Comparator.comparingInt(StudentRow::readiness).reversed().thenComparing(byName));
        }
        if (inactive != null && !inactive.isBlank()) {
            // "never" = never logged in; a number = not active for at least that many days (or never)
            Integer min = "never".equalsIgnoreCase(inactive.trim()) ? null : parseDays(inactive);
            shown = new ArrayList<>(shown.stream()
                    .filter(r -> min == null ? r.inactiveDays() == null : r.inactiveDays() == null || r.inactiveDays() >= min)
                    .toList());
        }
        if (search != null && !search.isBlank()) {
            String needle = search.trim().toLowerCase(Locale.ROOT);
            shown = new ArrayList<>(shown.stream()
                    .filter(r -> r.name().toLowerCase(Locale.ROOT).contains(needle)
                            || r.email().toLowerCase(Locale.ROOT).contains(needle)).toList());
        }
        int total = shown.size();
        List<String> batchNames = pool.stream().map(User::getBatch).filter(b -> b != null && !b.isBlank())
                .distinct().sorted().toList();
        if (size == null) {
            return new CohortResponse(counts, averages, shown, total, 0, 0, batchNames, CohortInsights.compute(rows));
        }
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int pageNo = Math.max(page == null ? 0 : page, 0);
        int from = Math.min(pageNo * pageSize, total);
        return new CohortResponse(counts, averages, new ArrayList<>(shown.subList(from, Math.min(from + pageSize, total))),
                total, pageNo, pageSize, batchNames, CohortInsights.compute(rows));
    }

    /** The expensive part: every student's scores, the band counts and the topic averages. */
    private Computed compute(List<User> students) {
        // Exam-preparation topics are not part of the placement score, so they are left out of every group figure.
        List<Topic> allTopics = topics.findAllByOrderBySortOrderAsc().stream().filter(t -> !t.isExamPrep()).toList();
        // userId -> (topicId -> latest percent)
        // A small group (a mentor's mentees) reads only its own rows. A big group (the whole department) reads all.
        List<Object[]> latestRows = students.isEmpty() ? List.of()
                : students.size() <= SMALL_GROUP
                ? attempts.findLatestScoredRowsForUsers(students.stream().map(User::getId).toList())
                : attempts.findLatestScoredRowsForAll();
        Map<Long, List<TopicScoring.Row>> byUser = new HashMap<>();
        for (Object[] r : latestRows) {
            byUser.computeIfAbsent((Long) r[0], k -> new ArrayList<>()).add(new TopicScoring.Row(
                    (Long) r[1], (Difficulty) r[2], ((Number) r[3]).intValue(), ((Number) r[4]).intValue()));
        }
        Map<Long, Map<Long, Integer>> latest = new HashMap<>();
        byUser.forEach((uid, list) -> latest.put(uid, TopicScoring.percentsOfRows(list)));

        java.time.Instant now = java.time.Instant.now();
        List<StudentRow> rows = new ArrayList<>();
        for (User s : students) {
            Map<Long, Integer> mine = latest.getOrDefault(s.getId(), Map.of());
            int tech = calc.average(percentsFor(allTopics, Track.TECHNICAL, mine, s.departmentId()));
            int soft = calc.average(percentsFor(allTopics, Track.SOFT_SKILLS, mine, s.departmentId()));
            int readiness = calc.readiness(tech, soft);
            rows.add(new StudentRow(s.getId(), s.getName(), s.getEmail(), s.getBatch(), tech, soft, readiness,
                    calc.band(readiness), (int) allTopics.stream().filter(t -> mine.containsKey(t.getId())).count(),
                    s.getMentor() == null ? null : s.getMentor().getId(),
                    s.getMentor() == null ? null : s.getMentor().getName(),
                    s.getLastLoginAt(), s.getLastActiveAt(), ActivityService.minutes(s), s.getLoginCount(),
                    InsightService.inactiveDays(s, now)));
        }

        Map<Band, Long> counts = new EnumMap<>(Band.class);
        for (Band b : Band.values()) {
            counts.put(b, 0L);
        }
        rows.forEach(r -> counts.merge(r.band(), 1L, Long::sum));

        List<TopicAverage> averages = new ArrayList<>();
        for (Topic t : allTopics) {
            int sum = 0;
            int n = 0;
            for (User s : students) {
                Integer p = latest.getOrDefault(s.getId(), Map.of()).get(t.getId());
                if (p != null) {
                    sum += p;
                    n++;
                }
            }
            averages.add(new TopicAverage(t.getCode(), t.getName(), n == 0 ? 0 : (int) Math.round((double) sum / n)));
        }
        averages.sort(Comparator.comparingInt(TopicAverage::averagePercent).thenComparing(TopicAverage::name));
        return new Computed(rows, counts, averages, allTopics);
    }

    /** Only topics this student's department can see count towards their score (shared topics plus their own). */
    private static List<Integer> percentsFor(List<Topic> allTopics, Track track, Map<Long, Integer> mine, Long dept) {
        List<Integer> list = new ArrayList<>();
        for (Topic t : allTopics) {
            if (t.getTrack() == track && t.visibleTo(dept)) {
                list.add(mine.get(t.getId()));
            }
        }
        return list;
    }

    private static int parseDays(String value) {
        try {
            return Math.max(0, Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("inactive must be a number of days or \"never\".");
        }
    }

    private static Band parseBand(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Band.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("band must be GETTING_STARTED, BUILDING or INTERVIEW_READY.");
        }
    }
}
