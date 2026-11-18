package com.jmit.preplacement.web;

import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.AuthService;
import com.jmit.preplacement.service.UserDataService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** A signed-in person's own account: accept the privacy notice, download their data. There is deliberately no self-delete: accounts and history are removed only by staff. */
@RestController
@RequestMapping("/api/me")
public class AccountController {

    private final AuthService auth;
    private final UserDataService data;

    public AccountController(AuthService auth, UserDataService data) {
        this.auth = auth;
        this.data = data;
    }

    @PostMapping("/consent")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void consent(@AuthenticationPrincipal UserPrincipal me) {
        auth.acceptConsent(me);
    }

    @GetMapping("/contact")
    public com.jmit.preplacement.dto.ContactDtos.ContactView contact(@AuthenticationPrincipal UserPrincipal me) {
        return data.contact(me.id());
    }

    @PutMapping("/contact")
    public com.jmit.preplacement.dto.ContactDtos.ContactView saveContact(
            @AuthenticationPrincipal UserPrincipal me,
            @Valid @RequestBody com.jmit.preplacement.dto.ContactDtos.ContactRequest body) {
        return data.saveContact(me.id(), body);
    }

    @GetMapping("/export")
    public UserDataService.Export export(@AuthenticationPrincipal UserPrincipal me) {
        return data.export(me.id());
    }

}
