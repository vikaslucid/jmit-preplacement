package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.ActivityDtos.ActivityView;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.ActivityService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/** Any signed-in person can report their own activity and read their own numbers. */
@RestController
@RequestMapping("/api/me")
public class ActivityController {

    private final ActivityService activity;

    public ActivityController(ActivityService activity) {
        this.activity = activity;
    }

    @PostMapping("/ping")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ping(@AuthenticationPrincipal UserPrincipal me) {
        activity.ping(me.id(), Instant.now());
    }

    @GetMapping("/activity")
    public ActivityView mine(@AuthenticationPrincipal UserPrincipal me) {
        return activity.activity(me.id());
    }
}
