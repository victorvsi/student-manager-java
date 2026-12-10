package com.victorvsi.studentmanager.auth;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JwtPropertiesTest {

  private static final String SECRET = "a-signing-secret-with-at-least-32-bytes";
  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @ParameterizedTest(name = "{0} valid={1}")
  @CsvSource({
    "PT1H, true",
    "PT1M, true",
    "PT24H, true",
    "PT0S, false",
    "-PT1H, false",
    "P2D, false"
  })
  void tokenLifetimeMustStayWithinBounds(String ttl, boolean valid) {
    var properties = new JwtProperties(SECRET, Duration.parse(ttl), "student-manager");

    assertThat(validator.validate(properties).isEmpty()).isEqualTo(valid);
  }
}
