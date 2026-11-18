package com.jmit.preplacement.config;

import com.jmit.preplacement.repository.UserRepository;
import com.jmit.preplacement.security.JwtAuthFilter;
import com.jmit.preplacement.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Stateless JWT security.
 * Public: health, register, login, and the React app's static files. Faculty-only: /api/faculty/**.
 * Everything else under /api needs a valid token.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, UserRepository users)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable) // not needed: no cookies, token travels in a header
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/health", "/api/auth/login", "/api/auth/forgot", "/api/auth/reset", "/error").permitAll()
                        // Admin and HOD run the department. What only the Admin may do (creating or resetting an
                        // HOD) is checked inside MentorService.
                        .requestMatchers("/api/hod/**").hasAnyRole("HOD", "VIEWER")
                        // Reading the placement board is for everyone logged in; changing it is for the Admin and HOD.
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/notices").hasAnyRole("HOD", "VIEWER")
                        .requestMatchers(org.springframework.http.HttpMethod.PUT, "/api/notices/*", "/api/notices/*/closed").hasAnyRole("HOD", "VIEWER")
                        .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/notices/*").hasAnyRole("HOD", "VIEWER")
                        .requestMatchers("/api/faculty/coding/**").hasAnyRole("FACULTY", "HOD", "VIEWER")
                        .requestMatchers("/api/faculty/**").hasAnyRole("FACULTY", "HOD")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()) // the React app's static files
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, ex) -> res.setStatus(HttpStatus.FORBIDDEN.value())))
                // Created here, not as a @Component, so Spring Boot does not also register it as a servlet filter.
                .addFilterBefore(new JwtAuthFilter(jwtService, users), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(props.cors().allowedOrigins());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cfg.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cfg);
        return source;
    }
}
