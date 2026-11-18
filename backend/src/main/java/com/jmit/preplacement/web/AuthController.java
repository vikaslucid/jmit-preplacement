package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.AuthDtos.*;
import com.jmit.preplacement.security.UserPrincipal;
import com.jmit.preplacement.service.AuthService;
import com.jmit.preplacement.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final PasswordResetService resets;

    public AuthController(AuthService auth, PasswordResetService resets) {
        this.auth = auth;
        this.resets = resets;
    }

    /** Always answers 204, whether or not the email has an account. */
    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgot(@Valid @RequestBody ForgotRequest request) {
        resets.request(request.email());
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody ResetRequest request) {
        resets.complete(request.token(), request.newPassword());
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@AuthenticationPrincipal UserPrincipal principal) {
        return auth.refresh(principal);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal UserPrincipal principal,
                               @Valid @RequestBody ChangePasswordRequest request) {
        auth.changePassword(principal, request);
    }

    @GetMapping("/me")
    public UserInfo me(@AuthenticationPrincipal UserPrincipal principal) {
        return auth.me(principal);
    }
}
