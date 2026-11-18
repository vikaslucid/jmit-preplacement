package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.ProgressDtos.DashboardResponse;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.ProgressService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class ProgressController {

    private final ProgressService progress;

    public ProgressController(ProgressService progress) {
        this.progress = progress;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal UserPrincipal me) {
        return progress.dashboard(me.id());
    }
}
