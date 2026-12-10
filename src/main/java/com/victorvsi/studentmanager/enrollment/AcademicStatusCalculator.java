package com.victorvsi.studentmanager.enrollment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/** Pure function that derives the academic status from grades (ADR 0004). */
public final class AcademicStatusCalculator {

  public static final BigDecimal APPROVAL_THRESHOLD = new BigDecimal("7.00");
  public static final BigDecimal RECOVERY_THRESHOLD = new BigDecimal("5.00");
  private static final int AVERAGE_SCALE = 2;

  private AcademicStatusCalculator() {}

  /** Weighted average rounded half-up to two decimals, or empty when there are no scores. */
  public static Optional<BigDecimal> weightedAverage(List<WeightedScore> scores) {
    if (scores.isEmpty()) {
      return Optional.empty();
    }
    var weightedSum = BigDecimal.ZERO;
    var totalWeight = 0;
    for (var score : scores) {
      weightedSum = weightedSum.add(score.score().multiply(BigDecimal.valueOf(score.weight())));
      totalWeight += score.weight();
    }
    return Optional.of(
        weightedSum.divide(BigDecimal.valueOf(totalWeight), AVERAGE_SCALE, RoundingMode.HALF_UP));
  }

  public static AcademicStatus evaluate(EnrollmentStatus status, List<WeightedScore> scores) {
    return switch (status) {
      case CANCELLED -> AcademicStatus.CANCELLED;
      case ACTIVE -> AcademicStatus.IN_PROGRESS;
      case COMPLETED -> finalStatus(scores);
    };
  }

  private static AcademicStatus finalStatus(List<WeightedScore> scores) {
    var average =
        weightedAverage(scores)
            .orElseThrow(() ->
                new IllegalStateException("A completed enrollment without grades is invalid"));
    if (average.compareTo(APPROVAL_THRESHOLD) >= 0) {
      return AcademicStatus.APPROVED;
    }
    if (average.compareTo(RECOVERY_THRESHOLD) >= 0) {
      return AcademicStatus.RECOVERY;
    }
    return AcademicStatus.FAILED;
  }
}
