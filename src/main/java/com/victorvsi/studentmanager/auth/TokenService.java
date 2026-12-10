package com.victorvsi.studentmanager.auth;

import com.victorvsi.studentmanager.auth.dto.TokenResponse;
import java.time.Clock;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
class TokenService {

  private static final String ROLE_PREFIX = "ROLE_";

  private final JwtEncoder jwtEncoder;
  private final JwtProperties properties;
  private final Clock clock;

  TokenService(JwtEncoder jwtEncoder, JwtProperties properties, Clock clock) {
    this.jwtEncoder = jwtEncoder;
    this.properties = properties;
    this.clock = clock;
  }

  TokenResponse issue(Authentication authentication) {
    var now = clock.instant();
    var roles =
        authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            // Spring Security also grants non-role authorities such as FACTOR_PASSWORD.
            .filter(authority -> authority.startsWith(ROLE_PREFIX))
            .map(authority -> authority.substring(ROLE_PREFIX.length()))
            .toList();
    var claims =
        JwtClaimsSet.builder()
            .issuer(properties.issuer())
            .subject(authentication.getName())
            .issuedAt(now)
            .expiresAt(now.plus(properties.tokenTtl()))
            .claim(SecurityConfig.ROLES_CLAIM, roles)
            .build();
    var header = JwsHeader.with(MacAlgorithm.HS256).build();
    var token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    return TokenResponse.bearer(token, properties.tokenTtl());
  }
}
