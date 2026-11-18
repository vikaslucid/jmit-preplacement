package com.jmit.preplacement.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Typed, validated application settings (everything under the "app." prefix).
 * The application refuses to start if the JWT secret is missing or too short.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @DefaultValue Readiness readiness,
        @DefaultValue Seed seed,
        @DefaultValue Registration registration,
        @DefaultValue Cors cors,
        @DefaultValue Mail mail,
        @DefaultValue WhatsApp whatsapp,
        @DefaultValue Quiz quiz) {

    /** Token signing settings. The secret must be at least 32 characters. */
    public record Jwt(
            @NotBlank @Size(min = 32, message = "app.jwt.secret must be at least 32 characters") String secret,
            @DefaultValue("120") @Positive long expiryMinutes) {
    }

    /** How the readiness score is calculated. Faculty can change these without code changes. */
    public record Readiness(
            @DefaultValue("0.6") @DecimalMin("0.0") @DecimalMax("1.0") double techWeight,
            @DefaultValue("40") int buildingCutoff,
            @DefaultValue("70") int readyCutoff) {
    }

    /** Optional first faculty account, created at startup if it does not exist. */
    public record Seed(String facultyName, String facultyEmail, String facultyPassword) {
    }

    /** If the list is empty, any email can register as a student. */
    public record Registration(@DefaultValue List<String> allowedEmailDomains) {
    }

    /** Outgoing email. Leave empty to run without email (staff can still reset passwords by hand). */
    public record Mail(@DefaultValue("") String from, @DefaultValue("") String publicUrl) {
    }

    /**
     * WhatsApp Cloud API (Meta). Reminders are sent only when token, phoneNumberId and template are all set.
     * The template must be approved in Meta Business Manager and have one body variable (the student's name).
     */
    public record WhatsApp(@DefaultValue("") String token, @DefaultValue("") String phoneNumberId,
                           @DefaultValue("") String template, @DefaultValue("en") String language,
                           @DefaultValue("https://graph.facebook.com/v20.0") String apiBase) {
        public boolean configured() {
            return !token.isBlank() && !phoneNumberId.isBlank() && !template.isBlank();
        }
    }

    /**
     * What a student sees after a SCORED level test. ALL shows the correct answer and explanation for every
     * question (best for learning). HIDE_KEY only marks right or wrong, so the key cannot be copied and shared;
     * students then use chapter practice, which always shows answers.
     */
    public record Quiz(@DefaultValue("ALL") String revealScored) {
        public boolean hideKeyOnScored() {
            return "HIDE_KEY".equalsIgnoreCase(revealScored);
        }
    }

    /** Browser origins allowed to call the API (the React app). */
    public record Cors(@DefaultValue("http://localhost:5173") List<String> allowedOrigins) {
    }
}
