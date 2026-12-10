package com.victorvsi.studentmanager.student;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {

  boolean existsByEmail(String email);

  boolean existsByEmailAndIdNot(String email, Long id);

  Page<Student> findByActive(boolean active, Pageable pageable);

  /**
   * Locks the student row so enrolling and deactivating the same student cannot interleave (an
   * inactive student must never end up with an active enrollment).
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT s FROM Student s WHERE s.id = :id")
  Optional<Student> findByIdForUpdate(@Param("id") Long id);

  @Query(value = "SELECT nextval('student_registration_seq')", nativeQuery = true)
  long nextRegistrationSequence();
}
