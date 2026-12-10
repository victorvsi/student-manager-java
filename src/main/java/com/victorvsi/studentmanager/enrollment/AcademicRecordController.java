package com.victorvsi.studentmanager.enrollment;

import com.victorvsi.studentmanager.enrollment.dto.AcademicRecordResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Academic record")
class AcademicRecordController {

  private final EnrollmentService enrollmentService;

  AcademicRecordController(EnrollmentService enrollmentService) {
    this.enrollmentService = enrollmentService;
  }

  @GetMapping("/api/students/{studentId}/academic-record")
  @Operation(summary = "Academic status of every enrollment of a student")
  AcademicRecordResponse academicRecord(@PathVariable Long studentId) {
    return enrollmentService.academicRecord(studentId);
  }
}
