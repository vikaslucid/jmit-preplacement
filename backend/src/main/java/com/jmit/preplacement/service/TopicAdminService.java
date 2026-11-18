package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Department;
import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.domain.Track;
import com.jmit.preplacement.dto.DepartmentDtos.TopicInput;
import com.jmit.preplacement.dto.DepartmentDtos.TopicView;
import com.jmit.preplacement.repository.TopicRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Creates and lists topics for the Admin and HODs.
 * An HOD can only create topics for their own department. The Admin can create a shared topic (no department)
 * or a topic for any department. Questions and videos are then added to the topic with the existing screens.
 */
@Service
public class TopicAdminService {

    private final TopicRepository topics;
    private final DepartmentScope scope;
    private final DepartmentService departments;
    private final TopicAccess access;
    private final AuditService audit;

    public TopicAdminService(TopicRepository topics, DepartmentScope scope, DepartmentService departments,
                             TopicAccess access, AuditService audit) {
        this.topics = topics;
        this.scope = scope;
        this.departments = departments;
        this.access = access;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<TopicView> list(UserPrincipal me) {
        return access.visible(topics.findAllByOrderBySortOrderAsc(), me.id()).stream().map(TopicAdminService::view).toList();
    }

    @Transactional
    public TopicView create(UserPrincipal me, TopicInput in) {
        String code = in.code().trim().toLowerCase(Locale.ROOT);
        if (topics.existsByCode(code)) throw ApiException.conflict("A topic with this code already exists.");
        Track track;
        try {
            track = Track.valueOf(in.track().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("track must be TECHNICAL or SOFT_SKILLS.");
        }
        Long mine = scope.of(me);
        Department dept = mine != null ? departments.require(mine)
                : in.departmentId() == null ? null : departments.require(in.departmentId());
        if (mine != null && track == Track.SOFT_SKILLS) {
            throw ApiException.forbidden("Soft-skills topics are shared by the whole college. Ask the Admin to add one.");
        }
        Topic t = new Topic();
        t.setCode(code);
        t.setName(in.name().trim());
        t.setTrack(track);
        t.setBlurb(in.blurb() == null || in.blurb().isBlank() ? null : in.blurb().trim());
        t.setSortOrder(topics.findAllByOrderBySortOrderAsc().stream().mapToInt(Topic::getSortOrder).max().orElse(0) + 1);
        t.setDepartment(dept);
        topics.save(t);
        audit.record("topic.create", code, "Created " + t.getName() + (dept == null ? " (shared)" : " for " + dept.getCode()));
        return view(t);
    }

    private static TopicView view(Topic t) {
        return new TopicView(t.getId(), t.getCode(), t.getName(), t.getTrack().name(),
                t.getDepartment() == null ? null : t.getDepartment().getCode());
    }
}
