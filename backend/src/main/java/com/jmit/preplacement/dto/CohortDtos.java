package com.jmit.preplacement.dto;

import com.jmit.preplacement.domain.Band;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** What faculty see for a batch of students. */
public final class CohortDtos {
    private CohortDtos() { }

    /** mentorId and mentorName are null for a student with no mentor. */
    public record StudentRow(Long id, String name, String email, String batch, int technicalPercent,
                             int softSkillsPercent, int readiness, Band band, int topicsTried,
                             Long mentorId, String mentorName,
                             Instant lastLoginAt, Instant lastActiveAt, int minutesSpent, int loginCount,
                             Integer inactiveDays) { }

    public record TopicAverage(String code, String name, int averagePercent) { }

    /**
     * students holds one page when the caller asked for paging (size given), otherwise everyone.
     * total is the number of students that match the filters, batches lists every batch name in the group (for the menu), page and size echo the request (size 0 = not paged).
     */
    public record CohortResponse(Map<Band, Long> bandCounts, List<TopicAverage> weakestTopicsFirst,
                                 List<StudentRow> students, int total, int page, int size,
                                 List<String> batches, Insights insights) { }

    /**
     * A summary of the WHOLE group (not just the page shown): headline numbers, how many students fall in each
     * readiness range (0-19, 20-39, 40-59, 60-79, 80-100) and the students who most need a mentor's attention.
     */
    public record Insights(int students, int averageReadiness, int interviewReady, int inactive7, int neverLoggedIn,
                           int notStarted, int[] readinessBuckets, List<Attention> attention) { }

    /** reason is a short sentence such as "Not active for 12 days"; severity 3 is the most urgent. */
    public record Attention(Long id, String name, String reason, int severity, int readiness) { }
}
