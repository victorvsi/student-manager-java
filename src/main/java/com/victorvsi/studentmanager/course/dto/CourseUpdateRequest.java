package com.victorvsi.studentmanager.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The course code is immutable, so it is not part of the update. */
public record CourseUpdateRequest(
    @NotBlank @Size(min = 3, max = 120) String name,
    @NotNull @Min(CourseLimits.MIN_WORKLOAD_HOURS) @Max(CourseLimits.MAX_WORKLOAD_HOURS)
        Integer workloadHours,
    @NotNull @Min(CourseLimits.MIN_CAPACITY) @Max(CourseLimits.MAX_CAPACITY) Integer capacity) {}
