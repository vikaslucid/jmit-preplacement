package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.DepartmentDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.DepartmentService;
import com.jmit.preplacement.service.TopicAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Departments and department topics. Under /api/hod, so the Admin and HODs only (see SecurityConfig);
 * the services narrow it further: an HOD sees only their own department, only the Admin changes departments.
 */
@RestController
@RequestMapping("/api/hod")
public class DepartmentController {

    private final DepartmentService departments;
    private final TopicAdminService topics;

    public DepartmentController(DepartmentService departments, TopicAdminService topics) {
        this.departments = departments;
        this.topics = topics;
    }

    @GetMapping("/departments")
    public List<DepartmentView> list(@AuthenticationPrincipal UserPrincipal me) {
        return departments.list(me);
    }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentView create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody DepartmentInput in) {
        return departments.create(me, in);
    }

    @PutMapping("/departments/{id}")
    public DepartmentView update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                                 @Valid @RequestBody DepartmentInput in) {
        return departments.update(me, id, in);
    }

    @DeleteMapping("/departments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        departments.delete(me, id);
    }

    @GetMapping("/topics")
    public List<TopicView> topics(@AuthenticationPrincipal UserPrincipal me) {
        return topics.list(me);
    }

    @PostMapping("/topics")
    @ResponseStatus(HttpStatus.CREATED)
    public TopicView createTopic(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody TopicInput in) {
        return topics.create(me, in);
    }
}
