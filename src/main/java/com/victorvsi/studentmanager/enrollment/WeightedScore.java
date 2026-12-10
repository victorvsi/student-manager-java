package com.victorvsi.studentmanager.enrollment;

import java.math.BigDecimal;
import java.util.Objects;

public record WeightedScore(BigDecimal score, int weight) {

  public WeightedScore {
    Objects.requireNonNull(score, "score must not be null");
    if (weight <= 0) {
      throw new IllegalArgumentException("weight must be positive: " + weight);
    }
  }
}
