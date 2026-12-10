package com.victorvsi.studentmanager.course;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

  boolean existsByCode(String code);

  /**
   * Locks the course row until the transaction ends, so concurrent enrollments cannot both pass the
   * capacity check and overbook the course.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT c FROM Course c WHERE c.id = :id")
  Optional<Course> findByIdForUpdate(@Param("id") Long id);
}
