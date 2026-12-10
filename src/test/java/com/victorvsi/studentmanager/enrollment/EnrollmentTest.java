package com.victorvsi.studentmanager.enrollment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.victorvsi.studentmanager.course.Course;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.student.Student;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EnrollmentTest {

  private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");

  private Enrollment enrollment;

  @BeforeEach
  void setUp() {
    var student =
        new Student("2026000001", "Ana Souza", "ana@example.com", LocalDate.of(2000, 1, 1), NOW);
    var course = new Course("JAV101", "Java Fundamentals", 60, 30);
    enrollment = new Enrollment(student, course, NOW);
  }

  @Test
  void newEnrollmentIsActiveAndInProgress() {
    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
    assertThat(enrollment.academicStatus()).isEqualTo(AcademicStatus.IN_PROGRESS);
    assertThat(enrollment.average()).isEmpty();
  }

  @Test
  void addsGradesAndExposesPartialAverage() {
    enrollment.addGrade("P1", new BigDecimal("6.00"), 1);
    enrollment.addGrade("P2", new BigDecimal("9.00"), 2);

    assertThat(enrollment.getGrades()).hasSize(2);
    assertThat(enrollment.average()).contains(new BigDecimal("8.00"));
  }

  @Test
  void rejectsDuplicateAssessmentIgnoringCase() {
    enrollment.addGrade("P1", BigDecimal.TEN, 1);

    assertThatThrownBy(() -> enrollment.addGrade(" p1 ", BigDecimal.ONE, 1))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("P1");
  }

  @Test
  void rejectsGradesOnCancelledEnrollment() {
    enrollment.cancel(NOW);

    assertThatThrownBy(() -> enrollment.addGrade("P1", BigDecimal.TEN, 1))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("not active");
  }

  @Test
  void rejectsCompletionWithoutGrades() {
    assertThatThrownBy(() -> enrollment.complete(NOW))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("without grades");
  }

  @Test
  void completedEnrollmentReportsFinalStatus() {
    enrollment.addGrade("P1", new BigDecimal("5.50"), 1);

    enrollment.complete(NOW);

    assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
    assertThat(enrollment.getClosedAt()).isEqualTo(NOW);
    assertThat(enrollment.academicStatus()).isEqualTo(AcademicStatus.RECOVERY);
  }

  @Test
  void cannotCancelTwice() {
    enrollment.cancel(NOW);

    assertThatThrownBy(() -> enrollment.cancel(NOW)).isInstanceOf(BusinessRuleException.class);
  }

  @Test
  void gradesListIsReadOnly() {
    assertThatThrownBy(() -> enrollment.getGrades().clear())
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
