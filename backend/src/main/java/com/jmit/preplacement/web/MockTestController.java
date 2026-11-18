package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.QuizDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.MockTestService;
import com.jmit.preplacement.service.MockTestService.MockStart;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Timed mock tests for students. Staff have no use for them (they would not be graded against anyone). */
@RestController
@RequestMapping("/api/mock")
public class MockTestController {

    public record MockSubmit(@NotEmpty @Size(max = 100) List<@Valid AnswerDto> answers) { }

    private final MockTestService mock;

    public MockTestController(MockTestService mock) {
        this.mock = mock;
    }

    @PostMapping("/start")
    public MockStart start(@AuthenticationPrincipal UserPrincipal me, @RequestParam Long topicId,
                           @RequestParam(required = false) String level, @RequestParam(required = false) Integer count) {
        return mock.start(me.id(), topicId, level, count);
    }

    @PostMapping("/{sessionId}/submit")
    public AttemptResult submit(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long sessionId,
                                @Valid @RequestBody MockSubmit body) {
        return mock.submit(me.id(), sessionId, body.answers());
    }
}
