package com.victorvsi.studentmanager.auth.dto;

import java.time.Duration;

/** {@code expiresIn} is in seconds, as in the OAuth 2.0 token response (RFC 6749). */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

  public static TokenResponse bearer(String token, Duration ttl) {
    return new TokenResponse(token, "Bearer", ttl.toSeconds());
  }
}
