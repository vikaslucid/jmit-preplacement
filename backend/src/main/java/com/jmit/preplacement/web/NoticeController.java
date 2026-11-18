package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.NoticeDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.NoticeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * The placement notice board. Reading needs a login (any role). Posting, editing, closing and deleting are limited
 * to the Admin and HOD in SecurityConfig.
 */
@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService service;

    public NoticeController(NoticeService service) {
        this.service = service;
    }

    @GetMapping
    public NoticeBoard board(@AuthenticationPrincipal UserPrincipal me) {
        return service.board(me);
    }

    @GetMapping("/count")
    public NewCount count(@AuthenticationPrincipal UserPrincipal me) {
        return service.newCount(me);
    }

    @PostMapping("/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void seen(@AuthenticationPrincipal UserPrincipal me) {
        service.markSeen(me);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoticeCreated create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody NoticeInput in) {
        return service.create(me, in);
    }

    @PutMapping("/{id}")
    public NoticeView update(@PathVariable Long id, @Valid @RequestBody NoticeInput in) {
        return service.update(id, in, null);
    }

    @PutMapping("/{id}/closed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void closed(@PathVariable Long id, @RequestBody ClosedRequest in) {
        service.setClosed(id, in.closed());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    public record ClosedRequest(boolean closed) { }
}
