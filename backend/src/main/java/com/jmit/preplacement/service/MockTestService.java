package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.MockSession;
import com.jmit.preplacement.dto.QuizDtos.*;
import com.jmit.preplacement.repository.MockSessionRepository;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Timed mock tests. Questions and scoring come from {@link QuizService} (so visibility rules and readiness numbers stay
 * identical to ordinary tests); this class only adds the clock: a stored start time, a fixed question list and a
 * single-use submit that must arrive within the limit plus a small grace for network delay.
 */
@Service
public class MockTestService {

    static final int SECONDS_PER_QUESTION = 60;
    static final int GRACE_SECONDS = 20;

    public record MockStart(Long sessionId, int limitSeconds, QuizResponse quiz) { }

    private final QuizService quizzes;
    private final MockSessionRepository sessions;
    private final UserRepository users;
    private final TopicRepository topics;

    public MockTestService(QuizService quizzes, MockSessionRepository sessions, UserRepository users, TopicRepository topics) {
        this.quizzes = quizzes;
        this.sessions = sessions;
        this.users = users;
        this.topics = topics;
    }

    @Transactional
    public MockStart start(Long userId, Long topicId, String level, Integer count) {
        QuizResponse quiz = quizzes.quiz(userId, topicId, level, null, count == null ? null : Math.max(10, count));   // a level test needs 10+   // checks topic visibility and level
        MockSession s = new MockSession();
        s.setUser(users.getReferenceById(userId));
        s.setTopic(topics.getReferenceById(topicId));
        s.setLevel(quiz.level() == null ? null : quiz.level().name());
        s.setQuestionIds(quiz.questions().stream().map(q -> String.valueOf(q.id())).collect(Collectors.joining(",")));
        s.setLimitSeconds(quiz.questions().size() * SECONDS_PER_QUESTION);
        sessions.save(s);
        return new MockStart(s.getId(), s.getLimitSeconds(), quiz);
    }

    @Transactional
    public AttemptResult submit(Long userId, Long sessionId, List<AnswerDto> answers) {
        MockSession s = sessions.findById(sessionId).orElseThrow(() -> ApiException.notFound("Mock test not found"));
        if (!s.getUser().getId().equals(userId)) {
            throw ApiException.notFound("Mock test not found");
        }
        if (s.getSubmittedAt() != null) {
            throw ApiException.badRequest("This mock test was already submitted.");
        }
        long elapsed = Duration.between(s.getStartedAt(), Instant.now()).getSeconds();
        if (elapsed > s.getLimitSeconds() + GRACE_SECONDS) {
            s.setSubmittedAt(Instant.now());
            throw ApiException.badRequest("Time is up. Start a new mock test.");
        }
        Set<String> allowed = Arrays.stream(s.getQuestionIds().split(",")).collect(Collectors.toSet());
        for (AnswerDto a : answers) {
            if (!allowed.contains(String.valueOf(a.questionId()))) {
                throw ApiException.badRequest("Question " + a.questionId() + " was not part of this mock test.");
            }
        }
        AttemptResult result = quizzes.submit(userId, s.getTopic().getId(), new SubmitRequest(answers, s.getLevel(), null));
        s.setSubmittedAt(Instant.now());
        s.setAttemptId(result.attemptId());
        return result;
    }
}
