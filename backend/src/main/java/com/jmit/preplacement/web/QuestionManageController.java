package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.ManageDtos.*;
import com.jmit.preplacement.service.QuestionManageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Faculty-only question management. Access is enforced in SecurityConfig for /api/faculty/**. */
@RestController
@RequestMapping("/api/faculty/questions")
public class QuestionManageController {

    private final QuestionManageService service;

    public QuestionManageController(QuestionManageService service) {
        this.service = service;
    }

    @GetMapping
    public List<QuestionAdminView> list(@RequestParam Long topicId,
                                        @RequestParam(required = false) String section,
                                        @RequestParam(required = false) String level) {
        return service.list(topicId, section, level);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionAdminView create(@Valid @RequestBody QuestionInput in) {
        return service.create(in);
    }

    @PutMapping("/{id}")
    public QuestionAdminView update(@PathVariable Long id, @Valid @RequestBody QuestionInput in) {
        return service.update(id, in);
    }

    @PutMapping("/{id}/reviewed")
    public QuestionAdminView reviewed(@PathVariable Long id, @RequestBody ReviewedInput in,
                                      @org.springframework.security.core.annotation.AuthenticationPrincipal
                                      com.jmit.preplacement.security.UserPrincipal me) {
        return service.setReviewed(id, in.reviewed(), me.email());
    }

    @PutMapping("/topics/{topicId}/handout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void handout(@PathVariable Long topicId, @Valid @RequestBody HandoutInput in) {
        service.updateHandout(topicId, in.handout());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        service.remove(id);
    }
}
