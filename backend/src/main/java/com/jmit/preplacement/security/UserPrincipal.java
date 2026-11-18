package com.jmit.preplacement.security;

import com.jmit.preplacement.domain.Role;

/** The logged-in user as seen by controllers (via @AuthenticationPrincipal). */
public record UserPrincipal(Long id, String email, String name, Role role) {
}
