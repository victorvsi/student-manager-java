package com.victorvsi.studentmanager.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Startup fails when JWT_SECRET is missing or shorter than HS256 requires (32 bytes), or when the
 * token lifetime is not between 1 minute and 24 hours (tokens cannot be revoked, ADR 0005).
 */
@Validated
@ConfigurationProperties("app.security")
record JwtProperties(
    @NotBlank @Size(min = 32) String jwtSecret,
    @NotNull Duration tokenTtl,
    @NotBlank String issuer) {

  static final Duration MIN_TOKEN_TTL = Duration.ofMinutes(1);
  static final Duration MAX_TOKEN_TTL = Duration.ofHours(24);

  @AssertTrue(message = "token-ttl must be between 1 minute and 24 hours")
  boolean isTokenTtlWithinLimits() {
    return tokenTtl == null
        || (tokenTtl.compareTo(MIN_TOKEN_TTL) >= 0 && tokenTtl.compareTo(MAX_TOKEN_TTL) <= 0);
  }
}
