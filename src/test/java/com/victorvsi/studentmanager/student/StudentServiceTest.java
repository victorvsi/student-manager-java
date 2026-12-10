package com.victorvsi.studentmanager.student;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.victorvsi.studentmanager.enrollment.EnrollmentRepository;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ConflictException;
import com.victorvsi.studentmanager.student.dto.StudentRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

  private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
  private static final StudentRequest REQUEST =
      new StudentRequest("Ana Souza", "Ana@Example.com", LocalDate.of(2000, 1, 1));

  @Mock private StudentRepository studentRepository;
  @Mock private EnrollmentRepository enrollmentRepository;

  private StudentService service;

  @BeforeEach
  void setUp() {
    service =
        new StudentService(
            studentRepository, enrollmentRepository, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void createsStudentWithYearPrefixedRegistrationAndNormalizedEmail() {
    when(studentRepository.existsByEmail("ana@example.com")).thenReturn(false);
    when(studentRepository.nextRegistrationSequence()).thenReturn(42L);
    when(studentRepository.save(any(Student.class))).thenAnswer(call -> call.getArgument(0));

    var response = service.create(REQUEST);

    assertThat(response.registrationNumber()).isEqualTo("2026000042");
    assertThat(response.email()).isEqualTo("ana@example.com");
    assertThat(response.active()).isTrue();
  }

  @Test
  void rejectsDuplicateEmail() {
    when(studentRepository.existsByEmail("ana@example.com")).thenReturn(true);

    assertThatThrownBy(() -> service.create(REQUEST))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("e-mail");
  }

  @Test
  void rejectsDeactivationWhileStudentHasActiveEnrollments() {
    var student =
        new Student("2026000001", "Ana", "ana@example.com", LocalDate.of(2000, 1, 1), NOW);
    when(studentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(student));
    when(enrollmentRepository.existsByStudentIdAndStatus(1L, EnrollmentStatus.ACTIVE))
        .thenReturn(true);

    assertThatThrownBy(() -> service.deactivate(1L))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("active enrollments");
    assertThat(student.isActive()).isTrue();
  }
}
