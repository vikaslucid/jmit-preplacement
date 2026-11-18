package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.domain.Track;
import com.jmit.preplacement.dto.ProgressDtos.*;
import com.jmit.preplacement.repository.AttemptRepository;
import com.jmit.preplacement.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Builds one student's dashboard from their latest attempt on each topic. */
@Service
@Transactional(readOnly = true)
public class ProgressService {

    private final TopicRepository topics;
    private final AttemptRepository attempts;
    private final ReadinessCalculator calc;

    private final TopicAccess access;

    public ProgressService(TopicRepository topics, AttemptRepository attempts, ReadinessCalculator calc,
                           TopicAccess access) {
        this.access = access;
        this.topics = topics;
        this.attempts = attempts;
        this.calc = calc;
    }

    public DashboardResponse dashboard(Long userId) {
        Map<Long, Integer> latest = TopicScoring.percents(attempts.findLatestScoredForUser(userId));

        List<TopicProgress> rows = new ArrayList<>();
        for (Topic t : access.visible(topics.findAllByOrderBySortOrderAsc(), userId)) {
            rows.add(new TopicProgress(t.getId(), t.getCode(), t.getName(), t.getTrack(), latest.get(t.getId()),
                    t.isExamPrep()));
        }

        int tech = calc.average(percents(rows, Track.TECHNICAL));
        int soft = calc.average(percents(rows, Track.SOFT_SKILLS));
        int readiness = calc.readiness(tech, soft);

        // Suggest the weakest topic; untried counts as 0, and ties go to the earlier topic.
        String next = rows.stream().filter(r -> !r.examPrep())
                .min(Comparator.comparingInt(r -> r.latestPercent() == null ? 0 : r.latestPercent()))
                .map(TopicProgress::code).orElse(null);

        List<AttemptSummary> recent = attempts.findTop10ByUserIdOrderByIdDesc(userId).stream()
                .map(a -> new AttemptSummary(a.getId(), a.getTopic().getCode(), a.getTopic().getName(),
                        a.getScore(), a.getTotal(), a.getTakenAt(),
                        a.getDifficulty() == null ? null : a.getDifficulty().name(), a.getSection(), a.isScored()))
                .toList();

        List<RewardsCalculator.Row> rewardRows = attempts.rewardRows(userId).stream()
                .map(o -> new RewardsCalculator.Row((java.time.Instant) o[0], (Integer) o[1], (Integer) o[2],
                        (Boolean) o[3], (Track) o[4], (Long) o[5]))
                .toList();
        var rewards = RewardsCalculator.compute(rewardRows,
                java.time.LocalDate.now(ActivityService.DAY_ZONE), readiness);

        return new DashboardResponse(readiness, calc.band(readiness), tech, soft, next, rows, recent, rewards);
    }

    private static List<Integer> percents(List<TopicProgress> rows, Track track) {
        List<Integer> list = new ArrayList<>();
        for (TopicProgress r : rows) {
            if (r.track() == track && !r.examPrep()) {
                list.add(r.latestPercent());
            }
        }
        return list;
    }
}
