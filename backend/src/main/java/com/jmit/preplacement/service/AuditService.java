package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.AuditEvent;
import com.jmit.preplacement.repository.AuditEventRepository;
import com.jmit.preplacement.security.UserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * The audit trail: changes made by mentors and the HOD (questions, videos, mentors, assignments, resets),
 * deletions, and security events. The actor is read from the current login, so callers only say what happened.
 */
@Service
public class AuditService {

    public record AuditView(Long id, Instant at, String actorEmail, String action, String target, String details) { }
    public record AuditPage(List<AuditView> events, long total, int page, int size) { }

    private final AuditEventRepository repo;

    public AuditService(AuditEventRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void record(String action, String target, String details) {
        Long id = null;
        String email = null;
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof UserPrincipal p) {
            id = p.id();
            email = p.email();
        }
        repo.save(new AuditEvent(id, email, action, target, details));
    }

    @Transactional(readOnly = true)
    public AuditPage list(int page, int size, String actionPrefix) {
        var pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 200));
        var result = actionPrefix == null || actionPrefix.isBlank()
                ? repo.findAllByOrderByIdDesc(pageable)
                : repo.findByActionStartingWithOrderByIdDesc(actionPrefix.trim(), pageable);
        return new AuditPage(result.getContent().stream().map(e -> new AuditView(e.getId(), e.getAt(),
                e.getActorEmail(), e.getAction(), e.getTarget(), e.getDetails())).toList(),
                result.getTotalElements(), pageable.getPageNumber(), pageable.getPageSize());
    }
}
