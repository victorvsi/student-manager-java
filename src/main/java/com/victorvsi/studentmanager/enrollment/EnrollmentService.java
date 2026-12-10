package com.victorvsi.studentmanager.enrollment;

import com.victorvsi.studentmanager.course.CourseRepository;
import com.victorvsi.studentmanager.enrollment.dto.AcademicRecordResponse;
import com.victorvsi.studentmanager.enrollment.dto.EnrollmentRequest;
import com.victorvsi.studentmanager.enrollment.dto.EnrollmentResponse;
import com.victorvsi.studentmanager.enrollment.dto.GradeRequest;
import com.victorvsi.studentmanager.enrollment.dto.GradeUpdateRequest;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ConflictException;
import com.victorvsi.studentmanager.shared.ResourceNotFoundException;
import com.victorvsi.studentmanager.student.StudentRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EnrollmentService {

  private final EnrollmentRepository enrollmentRepository;
  private final StudentRepository studentRepository;
  private final CourseRepository courseRepository;
  private final Clock clock;

  public EnrollmentService(
      EnrollmentRepository enrollmentRepository,
      StudentRepository studentRepository,
      CourseRepository courseRepository,
      Clock clock) {
    this.enrollmentRepository = enrollmentRepository;
    this.studentRepository = studentRepository;
    this.courseRepository = courseRepository;
    this.clock = clock;
  }

  @Transactional
  public EnrollmentResponse enroll(EnrollmentRequest request) {
    var student =
        studentRepository
            .findByIdForUpdate(request.studentId())
            .orElseThrow(() -> new ResourceNotFoundException("Student", request.studentId()));
    if (!student.isActive()) {
      throw new BusinessRuleException("An inactive student cannot enroll in courses");
    }
    var course =
        courseRepository
            .findByIdForUpdate(request.courseId())
            .orElseThrow(() -> new ResourceNotFoundException("Course", request.courseId()));
    if (enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(
        request.studentId(), request.courseId(), EnrollmentStatus.ACTIVE)) {
      throw new ConflictException("Student already has an active enrollment in this course");
    }
    var activeEnrollments =
        enrollmentRepository.countByCourseIdAndStatus(request.courseId(), EnrollmentStatus.ACTIVE);
    if (!course.hasSeatsFor(activeEnrollments)) {
      throw new BusinessRuleException("Course %s is full".formatted(course.getCode()));
    }
    var enrollment = new Enrollment(student, course, clock.instant());
    return EnrollmentResponse.from(enrollmentRepository.save(enrollment));
  }

  public EnrollmentResponse findById(Long id) {
    return EnrollmentResponse.from(getEnrollment(id));
  }

  @Transactional
  public EnrollmentResponse cancel(Long id) {
    var enrollment = getEnrollmentForUpdate(id);
    enrollment.cancel(clock.instant());
    return EnrollmentResponse.from(enrollment);
  }

  @Transactional
  public EnrollmentResponse complete(Long id) {
    var enrollment = getEnrollmentForUpdate(id);
    enrollment.complete(clock.instant());
    return EnrollmentResponse.from(enrollment);
  }

  @Transactional
  public EnrollmentResponse addGrade(Long enrollmentId, GradeRequest request) {
    var enrollment = getEnrollmentForUpdate(enrollmentId);
    enrollment.addGrade(request.assessment(), request.score(), request.weight());
    // Flush so the new grade gets its generated id before it is serialized.
    return EnrollmentResponse.from(enrollmentRepository.saveAndFlush(enrollment));
  }

  @Transactional
  public EnrollmentResponse changeGrade(
      Long enrollmentId, Long gradeId, GradeUpdateRequest request) {
    var enrollment = getEnrollmentForUpdate(enrollmentId);
    enrollment.changeGrade(gradeId, request.score(), request.weight());
    return EnrollmentResponse.from(enrollment);
  }

  @Transactional
  public void removeGrade(Long enrollmentId, Long gradeId) {
    getEnrollmentForUpdate(enrollmentId).removeGrade(gradeId);
  }

  public AcademicRecordResponse academicRecord(Long studentId) {
    var student =
        studentRepository
            .findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
    var enrollments = enrollmentRepository.findByStudentIdOrderByEnrolledAtDesc(studentId);
    return AcademicRecordResponse.of(student, enrollments);
  }

  private Enrollment getEnrollmentForUpdate(Long id) {
    return enrollmentRepository
        .findByIdForUpdate(id)
        .orElseThrow(() -> new ResourceNotFoundException("Enrollment", id));
  }

  private Enrollment getEnrollment(Long id) {
    return enrollmentRepository
        .findWithDetailsById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Enrollment", id));
  }
}
