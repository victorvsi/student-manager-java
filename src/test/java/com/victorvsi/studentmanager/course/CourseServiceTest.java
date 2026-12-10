package com.victorvsi.studentmanager.course;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.victorvsi.studentmanager.course.dto.CourseRequest;
import com.victorvsi.studentmanager.course.dto.CourseUpdateRequest;
import com.victorvsi.studentmanager.enrollment.EnrollmentRepository;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ConflictException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

  @Mock private CourseRepository courseRepository;
  @Mock private EnrollmentRepository enrollmentRepository;

  private CourseService service;

  @BeforeEach
  void setUp() {
    service = new CourseService(courseRepository, enrollmentRepository);
  }

  @Test
  void createsCourseWithUppercaseCode() {
    when(courseRepository.existsByCode("JAV101")).thenReturn(false);
    when(courseRepository.save(any(Course.class))).thenAnswer(call -> call.getArgument(0));

    var response = service.create(new CourseRequest("jav101", "Java Fundamentals", 60, 30));

    assertThat(response.code()).isEqualTo("JAV101");
  }

  @Test
  void rejectsDuplicateCode() {
    when(courseRepository.existsByCode("JAV101")).thenReturn(true);

    assertThatThrownBy(
            () -> service.create(new CourseRequest("JAV101", "Java Fundamentals", 60, 30)))
        .isInstanceOf(ConflictException.class);
  }

  @Test
  void rejectsCapacityBelowActiveEnrollments() {
    when(courseRepository.findByIdForUpdate(1L))
        .thenReturn(Optional.of(new Course("JAV101", "Java Fundamentals", 60, 30)));
    when(enrollmentRepository.countByCourseIdAndStatus(1L, EnrollmentStatus.ACTIVE))
        .thenReturn(10L);

    assertThatThrownBy(() -> service.update(1L, new CourseUpdateRequest("Java", 60, 5)))
        .isInstanceOf(BusinessRuleException.class)
        .hasMessageContaining("capacity");
  }

  @Test
  void rejectsDeletingCourseWithEnrollmentHistory() {
    when(courseRepository.findById(1L))
        .thenReturn(Optional.of(new Course("JAV101", "Java Fundamentals", 60, 30)));
    when(enrollmentRepository.existsByCourseId(1L)).thenReturn(true);

    assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(BusinessRuleException.class);
    verify(courseRepository, never()).delete(any());
  }
}
