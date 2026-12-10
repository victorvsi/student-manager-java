package com.victorvsi.studentmanager.enrollment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.victorvsi.studentmanager.course.Course;
import com.victorvsi.studentmanager.course.CourseRepository;
import com.victorvsi.studentmanager.enrollment.dto.EnrollmentRequest;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ConflictException;
import com.victorvsi.studentmanager.shared.ResourceNotFoundException;
import com.victorvsi.studentmanager.student.Student;
import com.victorvsi.studentmanager.student.StudentRepository;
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
class EnrollmentServiceTest {

  private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
  private static final long STUDENT_ID = 1L;
  private static final long COURSE_ID = 2L;
  private static final EnrollmentRequest REQUEST = new EnrollmentRequest(STUDENT_ID, COURSE_ID);

  @Mock private EnrollmentRepository enrollmentRepository;
  @Mock private StudentRepository studentRepository;
  @Mock private CourseRepository courseRepository;

  private EnrollmentService service;
  private Student student;
  private Course course;

  @BeforeEach
  void setUp() {
    service =
        new EnrollmentService(
            enrollmentRepository,
            studentRepository,
            courseRepository,
            Clock.fixed(NOW, ZoneOffset.UTC));
    student =
        new Student("2026000001", "Ana Souza", "ana@example.com", LocalDate.of(2000, 1, 1), NOW);
    course = new Course("JAV101", "Java Fundamentals", 60, 2);
  }

  @Test
  void enrollsActiveStudentInCourseWithFreeSeats() {
    when(studentRepository.findByIdForUpdate(STUDENT_ID)).thenReturn(Optional.of(student));
    when(courseRepository.findByIdForUpdate(COURSE_ID)).thenReturn(Optional.of(course));
    when(enrollmentRepository.countByCourseIdAndStatus(COURSE_ID, EnrollmentStatus.ACTIVE))
        .thenReturn(1L);
    when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(call -> call.getArgument(0));

    var response = service.enroll(REQUEST);

    assertThat(response.status()).isEqualTo(EnrollmentStatus.ACTIVE);
    assertThat(response.enrolledAt()).isEqualTo(NOW);
    assertThat(response.academicStatus()).isEqualTo(AcademicStatus.IN_PROGRESS);
  }

  @Test
  void rejectsUnknownStudent() {
    when(studentRepository.findByIdForUpdate(STUDENT_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.enroll(REQUEST)).isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void rejectsInactiveStudent() {
    student.deactivate();
    when(studentRepository.findByIdForUpdate(STUDENT_ID)).thenReturn(Optional.of(student));

    assertThatThrownBy(() -> service.enroll(REQUEST))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("inactive");
    verify(enrollmentRepository, never()).save(any());
  }

  @Test
  void rejectsSecondActiveEnrollmentInSameCourse() {
    when(studentRepository.findByIdForUpdate(STUDENT_ID)).thenReturn(Optional.of(student));
    when(courseRepository.findByIdForUpdate(COURSE_ID)).thenReturn(Optional.of(course));
    when(enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(
            STUDENT_ID, COURSE_ID, EnrollmentStatus.ACTIVE))
        .thenReturn(true);

    assertThatThrownBy(() -> service.enroll(REQUEST)).isInstanceOf(ConflictException.class);
  }

  @Test
  void rejectsEnrollmentWhenCourseIsFull() {
    when(studentRepository.findByIdForUpdate(STUDENT_ID)).thenReturn(Optional.of(student));
    when(courseRepository.findByIdForUpdate(COURSE_ID)).thenReturn(Optional.of(course));
    when(enrollmentRepository.countByCourseIdAndStatus(COURSE_ID, EnrollmentStatus.ACTIVE))
        .thenReturn(2L);

    assertThatThrownBy(() -> service.enroll(REQUEST))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("full");
  }
}
