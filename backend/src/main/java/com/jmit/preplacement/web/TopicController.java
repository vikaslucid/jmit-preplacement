package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.QuizDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    private final QuizService quizzes;

    public TopicController(QuizService quizzes) {
        this.quizzes = quizzes;
    }

    @GetMapping
    public List<TopicSummary> list(@AuthenticationPrincipal UserPrincipal me) {
        return quizzes.listTopics(me.id());
    }

    @GetMapping("/{id}")
    public TopicDetail detail(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        return quizzes.topic(me.id(), id);
    }

    @GetMapping("/{id}/quiz")
    public QuizResponse quiz(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                             @RequestParam(required = false) String level,
                             @RequestParam(required = false) String section,
                             @RequestParam(required = false) Integer count) {
        return quizzes.quiz(me.id(), id, level, section, count);
    }

    @PostMapping("/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResult submit(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                                @Valid @RequestBody SubmitRequest request) {
        return quizzes.submit(me.id(), id, request);
    }
}
