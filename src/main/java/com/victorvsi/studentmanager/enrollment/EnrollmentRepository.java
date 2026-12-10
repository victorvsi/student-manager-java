package com.victorvsi.studentmanager.enrollment;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

  long countByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

  boolean existsByStudentIdAndCourseIdAndStatus(
      Long studentId, Long courseId, EnrollmentStatus status);

  boolean existsByStudentIdAndStatus(Long studentId, EnrollmentStatus status);

  boolean existsByCourseId(Long courseId);

  @EntityGraph(attributePaths = {"student", "course", "grades"})
  Optional<Enrollment> findWithDetailsById(Long id);

  /**
   * Locks the enrollment row for every write to the aggregate (grades, cancel, complete). No fetch
   * join here: PostgreSQL rejects FOR UPDATE on the nullable side of an outer join.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT e FROM Enrollment e WHERE e.id = :id")
  Optional<Enrollment> findByIdForUpdate(@Param("id") Long id);

  @EntityGraph(attributePaths = {"course", "grades"})
  List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);
}
