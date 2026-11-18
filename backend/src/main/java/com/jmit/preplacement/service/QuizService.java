package com.jmit.preplacement.service;

import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.domain.Attempt;
import com.jmit.preplacement.domain.Difficulty;
import com.jmit.preplacement.domain.Question;
import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.dto.QuizDtos.*;
import com.jmit.preplacement.repository.AttemptRepository;
import com.jmit.preplacement.repository.QuestionRepository;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Topics, quizzes and server-side grading. The browser never receives the answer key before submitting.
 *
 * <p>There are three kinds of quiz:
 * <ul>
 *   <li><b>Level test</b> (level, no section): a random sample from one level. Scored.</li>
 *   <li><b>Section practice</b> (section, optional level): the questions of one chapter. Saved but not scored.</li>
 *   <li><b>Whole topic</b> (neither): only for topics without levels. Scored.</li>
 * </ul>
 */
@Service
public class QuizService {

    static final int DEFAULT_SAMPLE = 15;
    static final int MAX_SAMPLE = 30;
    /** A scored level test must contain at least this many answers (or the whole level, if smaller). */
    static final int MIN_SCORED_QUESTIONS = 10;

    private final TopicRepository topics;
    private final QuestionRepository questions;
    private final AttemptRepository attempts;
    private final UserRepository users;
    private final AppProperties props;
    private final TopicAccess access;

    public QuizService(TopicRepository topics, QuestionRepository questions, AttemptRepository attempts,
                       UserRepository users, AppProperties props, TopicAccess access) {
        this.access = access;
        this.props = props;
        this.topics = topics;
        this.questions = questions;
        this.attempts = attempts;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<TopicSummary> listTopics(Long userId) {
        Map<Long, Integer> counts = new HashMap<>();
        for (Object[] row : questions.countByTopic()) {
            counts.put((Long) row[0], ((Long) row[1]).intValue());
        }
        Map<Long, Integer> latest = TopicScoring.percents(attempts.findLatestScoredForUser(userId));
        return access.visible(topics.findAllByOrderBySortOrderAsc(), userId).stream()
                .map(t -> new TopicSummary(t.getId(), t.getCode(), t.getName(), t.getTrack(), t.getBlurb(),
                        counts.getOrDefault(t.getId(), 0), latest.get(t.getId()), t.isExamPrep()))
                .toList();
    }

    @Transactional(readOnly = true)
    public TopicDetail topic(Long userId, Long topicId) {
        Topic t = access.require(findTopic(topicId), userId);
        List<Question> qs = questions.findActiveByTopic(topicId);
        List<Attempt> mine = attempts.findLatestScoredForUser(userId).stream()
                .filter(a -> a.getTopic().getId().equals(topicId)).toList();
        Integer percent = TopicScoring.percents(mine).get(topicId);

        List<LevelInfo> levels = new ArrayList<>();
        Map<Difficulty, Integer> perLevel = TopicScoring.perLevel(mine);
        for (Difficulty d : Difficulty.values()) {
            int n = (int) qs.stream().filter(q -> q.getDifficulty() == d).count();
            if (n > 0) {
                levels.add(new LevelInfo(d, n, perLevel.get(d)));
            }
        }
        Map<String, Integer> sectionCounts = new LinkedHashMap<>();
        for (Question q : qs) {
            if (q.getSection() != null) {
                sectionCounts.merge(q.getSection(), 1, Integer::sum);
            }
        }
        List<SectionInfo> sections = sectionCounts.entrySet().stream()
                .map(e -> new SectionInfo(e.getKey(), e.getValue())).toList();

        return new TopicDetail(t.getId(), t.getCode(), t.getName(), t.getTrack(), t.getBlurb(), t.noteList(),
                t.getHandout(), qs.size(), percent, levels, sections, t.isExamPrep());
    }

    @Transactional(readOnly = true)
    public QuizResponse quiz(Long userId, Long topicId, String levelParam, String section, Integer count) {
        Topic t = access.require(findTopic(topicId), userId);
        Difficulty level = parseLevel(levelParam);
        String sec = blankToNull(section);
        List<Question> all = questions.findActiveByTopic(topicId);
        boolean hasLevels = all.stream().anyMatch(q -> q.getDifficulty() != null);

        if (!hasLevels) {
            if (level != null || sec != null) {
                throw ApiException.badRequest("This topic has no levels or sections.");
            }
            return new QuizResponse(t.getId(), t.getName(), null, null, true, toViews(all));
        }
        if (level == null && sec == null) {
            throw ApiException.badRequest("Choose a level (for a scored test) or a section (for practice).");
        }

        List<Question> pool = filter(all, level, sec);
        if (pool.isEmpty()) {
            throw ApiException.notFound("No questions match that level and section.");
        }
        if (sec == null) {                       // level test: random sample, scored
            int n = Math.min(pool.size(), clamp(count == null ? DEFAULT_SAMPLE : count));
            List<Question> shuffled = new ArrayList<>(pool);
            Collections.shuffle(shuffled);
            return new QuizResponse(t.getId(), t.getName(), level, null, true, toViews(shuffled.subList(0, n)));
        }
        // section practice: the section's questions in book order (easy to hard), not scored
        List<Question> limited = pool.subList(0, Math.min(pool.size(), MAX_SAMPLE));
        return new QuizResponse(t.getId(), t.getName(), level, sec, false, toViews(limited));
    }

    @Transactional
    public AttemptResult submit(Long userId, Long topicId, SubmitRequest req) {
        Topic topic = access.require(findTopic(topicId), userId);
        List<Question> all = questions.findActiveByTopic(topicId);
        Map<Long, Question> byId = all.stream().collect(Collectors.toMap(Question::getId, q -> q));
        boolean hasLevels = all.stream().anyMatch(q -> q.getDifficulty() != null);
        Difficulty level = parseLevel(req.level());
        String sec = blankToNull(req.section());

        if (!hasLevels && (level != null || sec != null)) {
            throw ApiException.badRequest("This topic has no levels or sections.");
        }
        if (hasLevels && level == null && sec == null) {
            throw ApiException.badRequest("Say which level or section this quiz was for.");
        }

        Map<Long, Integer> chosen = new HashMap<>();
        for (AnswerDto a : req.answers()) {
            Question q = byId.get(a.questionId());
            if (q == null) {
                throw ApiException.badRequest("Question " + a.questionId() + " does not belong to this topic.");
            }
            if (chosen.containsKey(q.getId())) {
                throw ApiException.badRequest("Question " + q.getId() + " was answered more than once.");
            }
            if ((level != null && q.getDifficulty() != level) || (sec != null && !sec.equals(q.getSection()))) {
                throw ApiException.badRequest("Question " + q.getId() + " does not belong to this quiz.");
            }
            int idx = a.selectedIndex();
            if (idx < -1 || idx >= q.getOptions().size()) {
                throw ApiException.badRequest("Invalid option for question " + q.getId() + ".");
            }
            chosen.put(q.getId(), idx);
        }

        boolean scored = sec == null;
        List<Question> graded;
        if (!hasLevels) {
            graded = all;                        // whole topic: unanswered questions count as wrong
        } else {
            graded = all.stream().filter(q -> chosen.containsKey(q.getId())).toList();
            if (scored) {
                int available = filter(all, level, null).size();
                int minimum = Math.min(MIN_SCORED_QUESTIONS, available);
                if (graded.size() < minimum) {
                    throw ApiException.badRequest("A level test needs at least " + minimum + " questions.");
                }
            }
        }

        int score = 0;
        List<QuestionReview> review = new ArrayList<>();
        List<String> answerCodes = new ArrayList<>();
        for (Question q : graded) {
            int sel = chosen.getOrDefault(q.getId(), -1);
            boolean correct = sel == q.getCorrectIndex();
            if (correct) {
                score++;
            }
            answerCodes.add(String.valueOf(sel));
            boolean hideKey = scored && props.quiz().hideKeyOnScored();
            review.add(new QuestionReview(q.getId(), q.getText(), q.getCode(), List.copyOf(q.getOptions()),
                    sel < 0 ? null : sel, hideKey && !correct ? null : q.getCorrectIndex(), correct,
                    hideKey && !correct ? null : q.getExplanation()));
        }

        Attempt attempt = new Attempt();
        attempt.setUser(users.getReferenceById(userId));
        attempt.setTopic(topic);
        attempt.setScore(score);
        attempt.setTotal(graded.size());
        attempt.setAnswers(String.join(",", answerCodes));
        attempt.setDifficulty(level);
        attempt.setSection(sec);
        attempt.setScored(scored);
        attempts.save(attempt);
        // Statistics for the faculty accuracy column: only questions the student actually answered.
        for (Question q : graded) {
            if (chosen.containsKey(q.getId()) && chosen.get(q.getId()) >= 0) {
                if (chosen.get(q.getId()) == q.getCorrectIndex()) {
                    questions.recordCorrectAnswer(q.getId());
                } else {
                    questions.recordWrongAnswer(q.getId());
                }
            }
        }

        return new AttemptResult(attempt.getId(), topic.getId(), topic.getName(), score, graded.size(),
                attempt.percent(), attempt.getTakenAt(), level, sec, scored, review);
    }

    // ---------- helpers ----------

    private static List<Question> filter(List<Question> all, Difficulty level, String section) {
        return all.stream()
                .filter(q -> level == null || q.getDifficulty() == level)
                .filter(q -> section == null || section.equals(q.getSection()))
                .toList();
    }

    private static List<QuestionView> toViews(List<Question> qs) {
        return qs.stream()
                .map(q -> new QuestionView(q.getId(), q.getText(), q.getCode(), q.getSection(), q.getDifficulty(),
                        List.copyOf(q.getOptions())))
                .toList();
    }

    private static Difficulty parseLevel(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Difficulty.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("level must be BEGINNER, INTERMEDIATE or ADVANCED.");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static int clamp(int n) {
        return Math.max(5, Math.min(MAX_SAMPLE, n));
    }

    private Topic findTopic(Long id) {
        return topics.findById(id).orElseThrow(() -> ApiException.notFound("Topic not found"));
    }
}
