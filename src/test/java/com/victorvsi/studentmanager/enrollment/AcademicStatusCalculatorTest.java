package com.victorvsi.studentmanager.enrollment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AcademicStatusCalculatorTest {

  private static WeightedScore score(String value, int weight) {
    return new WeightedScore(new BigDecimal(value), weight);
  }

  @Nested
  class WeightedAverage {

    @Test
    void returnsEmptyWhenThereAreNoScores() {
      assertThat(AcademicStatusCalculator.weightedAverage(List.of())).isEmpty();
    }

    @Test
    void weighsEachScoreByItsWeight() {
      // (6 * 1 + 9 * 2) / 3 = 8.00
      var scores = List.of(score("6", 1), score("9", 2));

      assertThat(AcademicStatusCalculator.weightedAverage(scores)).contains(new BigDecimal("8.00"));
    }

    @Test
    void roundsHalfUpToTwoDecimalPlaces() {
      // (7 + 7 + 8) / 3 = 7.3333...
      var scores = List.of(score("7", 1), score("7", 1), score("8", 1));

      assertThat(AcademicStatusCalculator.weightedAverage(scores)).contains(new BigDecimal("7.33"));
    }
  }

  @Nested
  class Evaluate {

    @Test
    void cancelledEnrollmentIsCancelledRegardlessOfScores() {
      var status =
          AcademicStatusCalculator.evaluate(EnrollmentStatus.CANCELLED, List.of(score("10", 1)));

      assertThat(status).isEqualTo(AcademicStatus.CANCELLED);
    }

    @Test
    void activeEnrollmentIsInProgressEvenWithHighScores() {
      var status =
          AcademicStatusCalculator.evaluate(EnrollmentStatus.ACTIVE, List.of(score("10", 1)));

      assertThat(status).isEqualTo(AcademicStatus.IN_PROGRESS);
    }

    @ParameterizedTest(name = "average {0} -> {1}")
    @CsvSource({
      "10.00, APPROVED",
      "7.00, APPROVED",
      "6.99, RECOVERY",
      "5.00, RECOVERY",
      "4.99, FAILED",
      "0.00, FAILED"
    })
    void completedEnrollmentUsesAverageThresholds(String average, AcademicStatus expected) {
      var status =
          AcademicStatusCalculator.evaluate(EnrollmentStatus.COMPLETED, List.of(score(average, 1)));

      assertThat(status).isEqualTo(expected);
    }

    @Test
    void completedEnrollmentWithoutScoresIsAnInvalidState() {
      assertThatThrownBy(
              () -> AcademicStatusCalculator.evaluate(EnrollmentStatus.COMPLETED, List.of()))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("without grades");
    }
  }
}
