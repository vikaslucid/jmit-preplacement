package com.jmit.preplacement.web;

import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.QuestionManageService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Lets a signed-in student flag a question that looks wrong. Teachers see the count in the Questions tab. */
@RestController
@RequestMapping("/api/questions")
public class QuestionReportController {

    private final QuestionManageService service;

    public QuestionReportController(QuestionManageService service) {
        this.service = service;
    }

    @PostMapping("/{id}/report")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void report(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        service.report(id, me.id());
    }
}
