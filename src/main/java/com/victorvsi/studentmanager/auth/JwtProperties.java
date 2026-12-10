package com.victorvsi.studentmanager.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Startup fails when JWT_SECRET is missing or shorter than HS256 requires (32 bytes). */
@Validated
@ConfigurationProperties("app.security")
record JwtProperties(
    @NotBlank @Size(min = 32) String jwtSecret,
    @NotNull Duration tokenTtl,
    @NotBlank String issuer) {}
