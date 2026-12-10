package com.victorvsi.studentmanager.student;

import com.victorvsi.studentmanager.enrollment.EnrollmentRepository;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ConflictException;
import com.victorvsi.studentmanager.shared.PageResponse;
import com.victorvsi.studentmanager.shared.ResourceNotFoundException;
import com.victorvsi.studentmanager.student.dto.StudentRequest;
import com.victorvsi.studentmanager.student.dto.StudentResponse;
import java.time.Clock;
import java.time.Year;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StudentService {

  private static final String RESOURCE = "Student";
  private static final String REGISTRATION_FORMAT = "%d%06d";

  private final StudentRepository studentRepository;
  private final EnrollmentRepository enrollmentRepository;
  private final Clock clock;

  public StudentService(
      StudentRepository studentRepository, EnrollmentRepository enrollmentRepository, Clock clock) {
    this.studentRepository = studentRepository;
    this.enrollmentRepository = enrollmentRepository;
    this.clock = clock;
  }

  @Transactional
  public StudentResponse create(StudentRequest request) {
    var email = Student.normalizeEmail(request.email());
    if (studentRepository.existsByEmail(email)) {
      throw duplicateEmail();
    }
    var student =
        new Student(
            nextRegistrationNumber(), request.name(), email, request.birthDate(), clock.instant());
    return StudentResponse.from(studentRepository.save(student));
  }

  public StudentResponse findById(Long id) {
    return StudentResponse.from(getStudent(id));
  }

  /** Lists students; {@code active} filters by status when given, otherwise lists everyone. */
  public PageResponse<StudentResponse> list(Boolean active, Pageable pageable) {
    var page =
        active == null
            ? studentRepository.findAll(pageable)
            : studentRepository.findByActive(active, pageable);
    return PageResponse.from(page.map(StudentResponse::from));
  }

  @Transactional
  public StudentResponse update(Long id, StudentRequest request) {
    var student = getStudent(id);
    var email = Student.normalizeEmail(request.email());
    if (studentRepository.existsByEmailAndIdNot(email, id)) {
      throw duplicateEmail();
    }
    student.updateDetails(request.name(), email, request.birthDate());
    return StudentResponse.from(student);
  }

  @Transactional
  public void deactivate(Long id) {
    var student =
        studentRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    if (enrollmentRepository.existsByStudentIdAndStatus(id, EnrollmentStatus.ACTIVE)) {
      throw new BusinessRuleException(
          "Student has active enrollments; cancel or complete them before deactivating");
    }
    student.deactivate();
  }

  private Student getStudent(Long id) {
    return studentRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
  }

  private String nextRegistrationNumber() {
    var year = Year.now(clock).getValue();
    return REGISTRATION_FORMAT.formatted(year, studentRepository.nextRegistrationSequence());
  }

  private static ConflictException duplicateEmail() {
    return new ConflictException("A student with this e-mail already exists");
  }
}
