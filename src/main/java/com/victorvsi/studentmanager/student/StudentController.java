package com.victorvsi.studentmanager.student;

import com.victorvsi.studentmanager.shared.PageResponse;
import com.victorvsi.studentmanager.student.dto.StudentRequest;
import com.victorvsi.studentmanager.student.dto.StudentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/students")
@Tag(name = "Students")
class StudentController {

  private final StudentService studentService;

  StudentController(StudentService studentService) {
    this.studentService = studentService;
  }

  @PostMapping
  @Operation(summary = "Register a student; the registration number is generated")
  ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
    var created = studentService.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping("/{id}")
  StudentResponse findById(@PathVariable Long id) {
    return studentService.findById(id);
  }

  @GetMapping
  @Operation(summary = "List students, optionally filtered by active status")
  PageResponse<StudentResponse> list(
      @RequestParam(required = false) Boolean active,
      @PageableDefault(sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
    return studentService.list(active, pageable);
  }

  @PutMapping("/{id}")
  StudentResponse update(@PathVariable Long id, @Valid @RequestBody StudentRequest request) {
    return studentService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Deactivate a student (logical delete)")
  ResponseEntity<Void> deactivate(@PathVariable Long id) {
    studentService.deactivate(id);
    return ResponseEntity.noContent().build();
  }
}
