package com.victorvsi.studentmanager.enrollment.dto;

import com.victorvsi.studentmanager.enrollment.AcademicStatus;
import com.victorvsi.studentmanager.enrollment.Enrollment;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Enrollment details; {@code average} is null until the first grade is recorded. */
public record EnrollmentResponse(
    Long id,
    Long studentId,
    String studentName,
    Long courseId,
    String courseCode,
    String courseName,
    EnrollmentStatus status,
    Instant enrolledAt,
    Instant closedAt,
    List<GradeResponse> grades,
    BigDecimal average,
    AcademicStatus academicStatus) {

  public static EnrollmentResponse from(Enrollment enrollment) {
    var student = enrollment.getStudent();
    var course = enrollment.getCourse();
    return new EnrollmentResponse(
        enrollment.getId(),
        student.getId(),
        student.getName(),
        course.getId(),
        course.getCode(),
        course.getName(),
        enrollment.getStatus(),
        enrollment.getEnrolledAt(),
        enrollment.getClosedAt(),
        enrollment.getGrades().stream().map(GradeResponse::from).toList(),
        enrollment.average().orElse(null),
        enrollment.academicStatus());
  }
}
