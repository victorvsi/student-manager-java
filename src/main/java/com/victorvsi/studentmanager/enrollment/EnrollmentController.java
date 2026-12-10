package com.victorvsi.studentmanager.enrollment;

import com.victorvsi.studentmanager.enrollment.dto.EnrollmentRequest;
import com.victorvsi.studentmanager.enrollment.dto.EnrollmentResponse;
import com.victorvsi.studentmanager.enrollment.dto.GradeRequest;
import com.victorvsi.studentmanager.enrollment.dto.GradeUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/enrollments")
@Tag(name = "Enrollments and grades")
class EnrollmentController {

  private final EnrollmentService enrollmentService;

  EnrollmentController(EnrollmentService enrollmentService) {
    this.enrollmentService = enrollmentService;
  }

  @PostMapping
  @Operation(summary = "Enroll a student in a course")
  ResponseEntity<EnrollmentResponse> enroll(@Valid @RequestBody EnrollmentRequest request) {
    var created = enrollmentService.enroll(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping("/{id}")
  @Operation(summary = "Enrollment with grades, average and academic status")
  EnrollmentResponse findById(@PathVariable Long id) {
    return enrollmentService.findById(id);
  }

  @PostMapping("/{id}/cancel")
  EnrollmentResponse cancel(@PathVariable Long id) {
    return enrollmentService.cancel(id);
  }

  @PostMapping("/{id}/complete")
  @Operation(summary = "Close the enrollment and fix its final academic status")
  EnrollmentResponse complete(@PathVariable Long id) {
    return enrollmentService.complete(id);
  }

  @PostMapping("/{id}/grades")
  @ResponseStatus(HttpStatus.CREATED)
  EnrollmentResponse addGrade(@PathVariable Long id, @Valid @RequestBody GradeRequest request) {
    return enrollmentService.addGrade(id, request);
  }

  @PutMapping("/{id}/grades/{gradeId}")
  EnrollmentResponse changeGrade(
      @PathVariable Long id,
      @PathVariable Long gradeId,
      @Valid @RequestBody GradeUpdateRequest request) {
    return enrollmentService.changeGrade(id, gradeId, request);
  }

  @DeleteMapping("/{id}/grades/{gradeId}")
  ResponseEntity<Void> removeGrade(@PathVariable Long id, @PathVariable Long gradeId) {
    enrollmentService.removeGrade(id, gradeId);
    return ResponseEntity.noContent().build();
  }
}
