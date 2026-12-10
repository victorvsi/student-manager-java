package com.victorvsi.studentmanager.enrollment.dto;

import com.victorvsi.studentmanager.enrollment.AcademicStatus;
import com.victorvsi.studentmanager.enrollment.Enrollment;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import com.victorvsi.studentmanager.student.Student;
import java.math.BigDecimal;
import java.util.List;

/** A student's academic standing across every enrollment, newest first. */
public record AcademicRecordResponse(
    Long studentId, String registrationNumber, String studentName, List<Entry> enrollments) {

  public static AcademicRecordResponse of(Student student, List<Enrollment> enrollments) {
    return new AcademicRecordResponse(
        student.getId(),
        student.getRegistrationNumber(),
        student.getName(),
        enrollments.stream().map(Entry::from).toList());
  }

  public record Entry(
      Long enrollmentId,
      String courseCode,
      String courseName,
      EnrollmentStatus status,
      BigDecimal average,
      AcademicStatus academicStatus) {

    static Entry from(Enrollment enrollment) {
      return new Entry(
          enrollment.getId(),
          enrollment.getCourse().getCode(),
          enrollment.getCourse().getName(),
          enrollment.getStatus(),
          enrollment.average().orElse(null),
          enrollment.academicStatus());
    }
  }
}
