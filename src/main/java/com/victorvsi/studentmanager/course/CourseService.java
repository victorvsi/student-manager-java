package com.victorvsi.studentmanager.course;

import com.victorvsi.studentmanager.course.dto.CourseRequest;
import com.victorvsi.studentmanager.course.dto.CourseResponse;
import com.victorvsi.studentmanager.course.dto.CourseUpdateRequest;
import com.victorvsi.studentmanager.enrollment.EnrollmentRepository;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ConflictException;
import com.victorvsi.studentmanager.shared.PageResponse;
import com.victorvsi.studentmanager.shared.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CourseService {

  private static final String RESOURCE = "Course";

  private final CourseRepository courseRepository;
  private final EnrollmentRepository enrollmentRepository;

  public CourseService(
      CourseRepository courseRepository, EnrollmentRepository enrollmentRepository) {
    this.courseRepository = courseRepository;
    this.enrollmentRepository = enrollmentRepository;
  }

  @Transactional
  public CourseResponse create(CourseRequest request) {
    var code = Course.normalizeCode(request.code());
    if (courseRepository.existsByCode(code)) {
      throw new ConflictException("A course with code %s already exists".formatted(code));
    }
    var course = new Course(code, request.name(), request.workloadHours(), request.capacity());
    return CourseResponse.from(courseRepository.save(course));
  }

  public CourseResponse findById(Long id) {
    return CourseResponse.from(getCourse(id));
  }

  public PageResponse<CourseResponse> list(Pageable pageable) {
    return PageResponse.from(courseRepository.findAll(pageable).map(CourseResponse::from));
  }

  @Transactional
  public CourseResponse update(Long id, CourseUpdateRequest request) {
    // Same lock as enrollment, so a concurrent enroll cannot slip past the new capacity.
    var course =
        courseRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    var activeEnrollments =
        enrollmentRepository.countByCourseIdAndStatus(id, EnrollmentStatus.ACTIVE);
    if (request.capacity() < activeEnrollments) {
      throw new BusinessRuleException(
          "New capacity %d is below the %d active enrollments"
              .formatted(request.capacity(), activeEnrollments));
    }
    course.updateDetails(request.name(), request.workloadHours(), request.capacity());
    return CourseResponse.from(course);
  }

  /** Hard delete, allowed only for courses that never had an enrollment. */
  @Transactional
  public void delete(Long id) {
    var course = getCourse(id);
    if (enrollmentRepository.existsByCourseId(id)) {
      throw new BusinessRuleException("Course has enrollment history and cannot be deleted");
    }
    courseRepository.delete(course);
  }

  private Course getCourse(Long id) {
    return courseRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
  }
}
