package com.victorvsi.studentmanager.student;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StudentRepository extends JpaRepository<Student, Long> {

  boolean existsByEmail(String email);

  boolean existsByEmailAndIdNot(String email, Long id);

  Page<Student> findByActive(boolean active, Pageable pageable);

  @Query(value = "SELECT nextval('student_registration_seq')", nativeQuery = true)
  long nextRegistrationSequence();
}
