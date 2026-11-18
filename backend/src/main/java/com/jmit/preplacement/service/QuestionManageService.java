package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Question;
import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.dto.ManageDtos.*;
import com.jmit.preplacement.repository.QuestionReportRepository;
import com.jmit.preplacement.repository.QuestionRepository;
import com.jmit.preplacement.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Lets faculty add, change and remove questions without touching code or the seed file.
 *
 * <p>Removing sets active=false instead of deleting the row. The seeder adds seed questions by key, so a
 * hard delete would bring a removed seed question back on the next start. Questions added here get a
 * "custom-" key, which also protects them from the seeder's clean-up of old keyless questions.
 */
@Service
public class QuestionManageService {

    private final QuestionRepository questions;
    private final TopicRepository topics;
    private final AuditService audit;
    private final QuestionReportRepository reports;
    private final TopicAccess access;

    public QuestionManageService(QuestionRepository questions, TopicRepository topics, AuditService audit,
                                 QuestionReportRepository reports, TopicAccess access) {
        this.access = access;
        this.audit = audit;
        this.reports = reports;
        this.questions = questions;
        this.topics = topics;
    }

    @Transactional(readOnly = true)
    public List<QuestionAdminView> list(Long topicId, String section, String level) {
        access.requireCurrent(topics.findById(topicId).orElseThrow(() -> ApiException.notFound("Topic not found")));
        List<Question> active = questions.findActiveByTopic(topicId);
        Map<Long, Integer> reportCounts = new HashMap<>();
        if (!active.isEmpty()) {
            for (Object[] row : reports.countByQuestionIds(active.stream().map(Question::getId).toList())) {
                reportCounts.put((Long) row[0], ((Long) row[1]).intValue());
            }
        }
        return active.stream()
                .filter(q -> section == null || section.isBlank() || section.equals(q.getSection()))
                .filter(q -> level == null || level.isBlank() || (q.getDifficulty() != null
                        && q.getDifficulty().name().equalsIgnoreCase(level.trim())))
                .map(q -> view(q, reportCounts.getOrDefault(q.getId(), 0)))
                .toList();
    }

    @Transactional
    public QuestionAdminView create(QuestionInput in) {
        Topic topic = access.requireCurrent(topics.findById(in.topicId()).orElseThrow(() -> ApiException.notFound("Topic not found")));
        List<Question> existing = questions.findByTopicIdOrderBySortOrderAsc(topic.getId());
        validate(in, existing);
        Question q = new Question();
        q.setTopic(topic);
        q.setKey("custom-" + UUID.randomUUID());
        q.setSortOrder(existing.stream().mapToInt(Question::getSortOrder).max().orElse(0) + 1);
        apply(q, in);
        Question saved = questions.save(q);
        audit.record("question.add", topic.getCode() + " #" + saved.getId(), shorten(in.text()));
        return view(saved, 0);
    }

    @Transactional
    public QuestionAdminView update(Long id, QuestionInput in) {
        Question q = find(id);
        if (!q.getTopic().getId().equals(in.topicId())) {
            throw ApiException.badRequest("A question cannot be moved to another topic.");
        }
        validate(in, questions.findByTopicIdOrderBySortOrderAsc(q.getTopic().getId()));
        apply(q, in);
        q.resetStats();
        reports.deleteByQuestionId(q.getId());
        audit.record("question.edit", q.getTopic().getCode() + " #" + q.getId(), shorten(in.text()));
        return view(q, 0);
    }

    /** A teacher marks a question as checked (or clears the mark). */
    @Transactional
    public QuestionAdminView setReviewed(Long id, boolean reviewed, String byEmail) {
        Question q = find(id);
        q.setReviewedAt(reviewed ? java.time.Instant.now() : null);
        q.setReviewedBy(reviewed ? byEmail : null);
        audit.record(reviewed ? "question.review" : "question.unreview", q.getTopic().getCode() + " #" + q.getId(), "");
        return view(q, reports.countByQuestionIds(List.of(q.getId())).stream().findFirst().map(r -> ((Long) r[1]).intValue()).orElse(0));
    }

    @Transactional
    public void remove(Long id) {
        Question q = find(id);
        q.setActive(false);
        audit.record("question.remove", q.getTopic().getCode() + " #" + q.getId(), shorten(q.getText()));
    }

    // ---------- helpers ----------

    private static String shorten(String s) {
        return s.length() <= 120 ? s : s.substring(0, 120) + "...";
    }

    private Question find(Long id) {
        Question q = questions.findById(id).filter(Question::isActive)
                .orElseThrow(() -> ApiException.notFound("Question not found"));
        access.requireCurrent(q.getTopic());
        return q;
    }

    private static void validate(QuestionInput in, List<Question> existingInTopic) {
        int n = in.options().size();
        if (in.correctIndex() < 0 || in.correctIndex() >= n) {
            throw ApiException.badRequest("The correct answer must be one of the options.");
        }
        if (new HashSet<>(in.options().stream().map(String::trim).toList()).size() != n) {
            throw ApiException.badRequest("Options must be different from each other.");
        }
        // A topic that already uses levels needs every question to have one, otherwise it would never be asked.
        boolean topicHasLevels = existingInTopic.stream().anyMatch(q -> q.isActive() && q.getDifficulty() != null);
        if (topicHasLevels && in.level() == null) {
            throw ApiException.badRequest("This topic uses levels, so choose Beginner, Intermediate or Advanced.");
        }
        if (topicHasLevels && (in.section() == null || in.section().isBlank())) {
            throw ApiException.badRequest("This topic uses sections, so enter a section name.");
        }
    }

    private static void apply(Question q, QuestionInput in) {
        q.setDifficulty(in.level());
        q.setSection(in.section() == null || in.section().isBlank() ? null : in.section().trim());
        q.setText(in.text().trim());
        q.setCode(in.code() == null || in.code().isBlank() ? null : in.code());
        q.setOptions(new ArrayList<>(in.options().stream().map(String::trim).toList()));
        q.setCorrectIndex(in.correctIndex());
        q.setExplanation(in.explanation() == null || in.explanation().isBlank() ? null : in.explanation().trim());
    }

    private static QuestionAdminView view(Question q, int reportCount) {
        return new QuestionAdminView(q.getId(), q.getKey(), q.getTopic().getId(), q.getDifficulty(), q.getSection(),
                q.getText(), q.getCode(), List.copyOf(q.getOptions()), q.getCorrectIndex(), q.getExplanation(),
                q.getTimesAnswered(), q.getTimesCorrect(), q.getReviewedAt(), q.getReviewedBy(), reportCount);
    }

    /** A student says a question looks wrong. Repeating it is harmless: one report per student per question. */
    @Transactional
    public void report(Long questionId, Long userId) {
        find(questionId);
        if (!reports.existsByQuestionIdAndUserId(questionId, userId)) {
            reports.save(new com.jmit.preplacement.domain.QuestionReport(questionId, userId));
        }
    }

    /** A teacher or admin replaces a topic's handout. Blank clears it (the topic then shows only the quick points). */
    @Transactional
    public void updateHandout(Long topicId, String markdown) {
        Topic t = access.requireCurrent(topics.findById(topicId).orElseThrow(() -> ApiException.notFound("Topic not found")));
        t.setHandout(markdown == null || markdown.isBlank() ? null : markdown);
        audit.record("handout.edit", t.getCode(), (markdown == null ? 0 : markdown.length()) + " characters");
    }
}
