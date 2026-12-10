package com.victorvsi.studentmanager.student.dto;

import com.victorvsi.studentmanager.student.Student;
import java.time.Instant;
import java.time.LocalDate;

public record StudentResponse(
    Long id,
    String registrationNumber,
    String name,
    String email,
    LocalDate birthDate,
    boolean active,
    Instant createdAt) {

  public static StudentResponse from(Student student) {
    return new StudentResponse(
        student.getId(),
        student.getRegistrationNumber(),
        student.getName(),
        student.getEmail(),
        student.getBirthDate(),
        student.isActive(),
        student.getCreatedAt());
  }
}
