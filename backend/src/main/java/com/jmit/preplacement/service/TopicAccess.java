package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Topic;
import com.jmit.preplacement.domain.User;
import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Decides which topics a person may see or manage.
 *
 * <p>A topic with no department is shared and visible to everyone. A topic with a department is visible only to
 * students, mentors and HODs of that department. The Admin (college level) sees every topic.
 * A topic from another department answers "not found", so its existence is not revealed.
 */
@Service
public class TopicAccess {

    private final UserRepository users;

    public TopicAccess(UserRepository users) {
        this.users = users;
    }

    /** Topics this user may see, in the order given. */
    @Transactional(readOnly = true)
    public List<Topic> visible(List<Topic> all, Long userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.isHead()) return all;
        Long dept = u.departmentId();
        return all.stream().filter(t -> t.visibleTo(dept)).toList();
    }

    @Transactional(readOnly = true)
    public boolean canSee(Topic t, Long userId) {
        return visible(List.of(t), userId).size() == 1;
    }

    /** Throws "not found" unless this user may see the topic. */
    public Topic require(Topic t, Long userId) {
        if (!canSee(t, userId)) throw ApiException.notFound("Topic not found");
        return t;
    }

    /** Same, for whoever is making the current request. */
    public Topic requireCurrent(Topic t) {
        return require(t, currentUserId());
    }

    public List<Topic> visibleToCurrent(List<Topic> all) {
        return visible(all, currentUserId());
    }

    private static Long currentUserId() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof UserPrincipal p)) {
            throw ApiException.forbidden("Not signed in.");
        }
        return p.id();
    }
}
