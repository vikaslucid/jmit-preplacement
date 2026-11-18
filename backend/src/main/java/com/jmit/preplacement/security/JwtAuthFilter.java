package com.jmit.preplacement.security;

import com.jmit.preplacement.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Reads "Authorization: Bearer <token>", looks the user up, and marks the request as authenticated.
 * An invalid or missing token simply leaves the request anonymous; the security rules then answer 401.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository users;

    public JwtAuthFilter(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            jwtService.parseUserId(header.substring(7))
                    .flatMap(users::findById)
                    .ifPresent(user -> {
                        UserPrincipal principal =
                                new UserPrincipal(user.getId(), user.getEmail(), user.getName(), user.effectiveRole());
                        // The HOD also holds the mentor (FACULTY) authority.
                        List<SimpleGrantedAuthority> roles = user.effectiveRole() == com.jmit.preplacement.domain.Role.HOD
                                ? List.of(new SimpleGrantedAuthority("ROLE_HOD"), new SimpleGrantedAuthority("ROLE_FACULTY"))
                                : List.of(new SimpleGrantedAuthority("ROLE_" + user.effectiveRole().name()));
                        var auth = new UsernamePasswordAuthenticationToken(principal, null, roles);
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
        }
        chain.doFilter(request, response);
    }
}
