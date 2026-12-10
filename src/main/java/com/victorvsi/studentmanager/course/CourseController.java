package com.victorvsi.studentmanager.course;

import com.victorvsi.studentmanager.course.dto.CourseRequest;
import com.victorvsi.studentmanager.course.dto.CourseResponse;
import com.victorvsi.studentmanager.course.dto.CourseUpdateRequest;
import com.victorvsi.studentmanager.shared.PageResponse;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/courses")
@Tag(name = "Courses")
class CourseController {

  private final CourseService courseService;

  CourseController(CourseService courseService) {
    this.courseService = courseService;
  }

  @PostMapping
  ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
    var created = courseService.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping("/{id}")
  CourseResponse findById(@PathVariable Long id) {
    return courseService.findById(id);
  }

  @GetMapping
  PageResponse<CourseResponse> list(
      @PageableDefault(sort = "code", direction = Sort.Direction.ASC) Pageable pageable) {
    return courseService.list(pageable);
  }

  @PutMapping("/{id}")
  CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseUpdateRequest request) {
    return courseService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Delete a course that never had enrollments")
  ResponseEntity<Void> delete(@PathVariable Long id) {
    courseService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
