package com.jmit.preplacement.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.domain.*;
import com.jmit.preplacement.repository.QuestionRepository;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.repository.VideoRepository;
import com.jmit.preplacement.domain.Video;
import com.jmit.preplacement.service.YouTubeLinks;
import com.jmit.preplacement.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Runs at startup. Adds any topics from seed/topics.json that are not in the database yet (matched by code),
 * and creates the first faculty account if one is configured. Existing topics are never overwritten,
 * so edits made later are safe.
 */
@Component
@org.springframework.core.annotation.Order(1)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    record SeedQuestion(String key, Difficulty difficulty, String section, String text, String code,
                        List<String> options, int correctIndex, String explanation) { }
    record SeedTopic(String code, String name, Track track, String blurb, List<String> notes,
                     List<SeedQuestion> questions, Boolean examPrep) { }

    private final TopicRepository topics;
    private final QuestionRepository questions;
    private final UserRepository users;
    private final VideoRepository videos;
    private final PasswordEncoder encoder;
    private final AppProperties props;
    private final ObjectMapper mapper;

    public DataSeeder(TopicRepository topics, QuestionRepository questions, UserRepository users, VideoRepository videos,
                      PasswordEncoder encoder, AppProperties props, ObjectMapper mapper) {
        this.topics = topics;
        this.questions = questions;
        this.users = users;
        this.videos = videos;
        this.encoder = encoder;
        this.props = props;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        seedTopics();
        seedVideos();
        seedFaculty();
    }

    record SeedVideo(String topicCode, String url, String title, String note) { }

    /**
     * Starter video lessons. Added only while the videos table is empty, so a teacher who removes a starter
     * video is not undone on the next start (but removing every video brings the starters back).
     */
    private void seedVideos() throws IOException {
        if (videos.count() > 0) return;
        List<SeedVideo> seed;
        try (InputStream in = new ClassPathResource("seed/videos.json").getInputStream()) {
            seed = mapper.readValue(in, mapper.getTypeFactory().constructCollectionType(List.class, SeedVideo.class));
        }
        for (SeedVideo sv : seed) {
            Topic t = topics.findByCode(sv.topicCode()).orElse(null);
            if (t == null) continue;
            YouTubeLinks.Parsed p = YouTubeLinks.parse(sv.url());
            videos.save(new Video(t, p.kind(), p.id(), sv.title(), sv.note()));
        }
        log.info("Added {} starter video lessons", seed.size());
    }

    private void seedTopics() throws IOException {
        List<SeedTopic> seed;
        try (InputStream in = new ClassPathResource("seed/topics.json").getInputStream()) {
            seed = mapper.readValue(in, mapper.getTypeFactory().constructCollectionType(List.class, SeedTopic.class));
        }
        int order = 0;
        for (SeedTopic st : seed) {
            order++;
            Topic t = topics.findByCode(st.code()).orElse(null);
            if (t == null) {
                t = new Topic();
                t.setCode(st.code());
                t.setName(st.name());
                t.setTrack(st.track());
                t.setBlurb(st.blurb());
                t.setNotes(String.join("\n", st.notes()));
                t.setSortOrder(order);
                t.setExamPrep(Boolean.TRUE.equals(st.examPrep()));
                topics.save(t);
            } else if (Boolean.TRUE.equals(st.examPrep()) && !t.isExamPrep()) {
                t.setExamPrep(true);
                topics.save(t);
            }
            if (t.getHandout() == null || t.getHandout().isBlank()) {
                String md = loadHandout(st.code());
                if (md != null) {
                    t.setHandout(md);
                    topics.save(t);
                }
            }
            syncQuestions(t, st);
        }
    }

    /** The starter handout for a topic (seed/handouts/code.md), or null if there is none. */
    private String loadHandout(String code) throws IOException {
        ClassPathResource res = new ClassPathResource("seed/handouts/" + code + ".md");
        if (!res.exists()) {
            return null;
        }
        try (InputStream in = res.getInputStream()) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    /**
     * Adds seed questions the topic does not have yet. Questions with a key are matched by key, so running
     * this on every start never duplicates them. If the seed uses keys, older keyless questions of that topic
     * (from the first version of the app) are replaced. Topic text and edited questions are never overwritten.
     */
    private void syncQuestions(Topic t, SeedTopic st) {
        boolean seedUsesKeys = st.questions().stream().anyMatch(q -> q.key() != null);
        List<Question> existing = questions.findByTopicIdOrderBySortOrderAsc(t.getId());

        if (!seedUsesKeys) {
            if (!existing.isEmpty()) {
                return;                                  // plain topic already seeded
            }
        } else {
            List<Question> legacy = existing.stream().filter(q -> q.getKey() == null).toList();
            if (!legacy.isEmpty()) {
                questions.deleteAll(legacy);
                log.info("Replaced {} old questions in topic '{}'", legacy.size(), t.getCode());
            }
        }
        java.util.Set<String> haveKeys = existing.stream().map(Question::getKey)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        int qOrder = existing.stream().filter(q -> q.getKey() != null).mapToInt(Question::getSortOrder).max().orElse(0);

        int added = 0;
        for (SeedQuestion sq : st.questions()) {
            if (sq.correctIndex() < 0 || sq.correctIndex() >= sq.options().size()) {
                throw new IllegalStateException("Bad correctIndex in seed question: " + sq.text());
            }
            if (sq.key() != null && haveKeys.contains(sq.key())) {
                continue;
            }
            Question q = new Question();
            q.setTopic(t);
            q.setKey(sq.key());
            q.setDifficulty(sq.difficulty());
            q.setSection(sq.section());
            q.setText(sq.text());
            q.setCode(sq.code());
            q.setOptions(new java.util.ArrayList<>(sq.options()));
            q.setCorrectIndex(sq.correctIndex());
            q.setExplanation(sq.explanation());
            q.setSortOrder(++qOrder);
            questions.save(q);
            added++;
        }
        if (added > 0) {
            log.info("Topic '{}': added {} questions", t.getCode(), added);
        }
    }

    /**
     * The first account (from the app.seed.faculty-* settings) is the head of department. A database from an
     * earlier version has this account as plain faculty, so it is promoted when no HOD exists yet.
     */
    private void seedFaculty() {
        AppProperties.Seed s = props.seed();
        if (s == null || isBlank(s.facultyEmail()) || isBlank(s.facultyPassword())) {
            return;
        }
        String email = AuthService.normalise(s.facultyEmail());
        User existing = users.findByEmail(email).orElse(null);
        if (existing != null) {
            if (existing.getRole() == Role.FACULTY && !users.existsByHeadTrue()) {
                existing.setHead(true);
                log.info("Promoted {} to HOD (no HOD existed)", email);
            }
            return;
        }
        if (s.facultyPassword().length() < 8) {
            throw new IllegalStateException("app.seed.faculty-password must be at least 8 characters");
        }
        User u = new User();
        u.setName(isBlank(s.facultyName()) ? "Head of Department" : s.facultyName().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(s.facultyPassword()));
        u.setRole(Role.FACULTY);
        u.setHead(true);
        users.save(u);
        log.info("Created initial HOD account {}", email);
    }

    private static boolean isBlank(String v) {
        return v == null || v.isBlank();
    }
}
