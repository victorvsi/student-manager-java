package com.victorvsi.studentmanager.enrollment;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

  long countByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

  boolean existsByStudentIdAndCourseIdAndStatus(
      Long studentId, Long courseId, EnrollmentStatus status);

  boolean existsByStudentIdAndStatus(Long studentId, EnrollmentStatus status);

  boolean existsByCourseId(Long courseId);

  @EntityGraph(attributePaths = {"student", "course", "grades"})
  Optional<Enrollment> findWithDetailsById(Long id);

  @EntityGraph(attributePaths = {"course", "grades"})
  List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);
}
