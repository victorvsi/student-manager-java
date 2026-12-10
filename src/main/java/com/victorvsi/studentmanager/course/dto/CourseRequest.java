package com.victorvsi.studentmanager.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CourseRequest(
    @NotBlank
        @Pattern(regexp = "^[A-Za-z]{3}\\d{3}$", message = "must be 3 letters followed by 3 digits")
        String code,
    @NotBlank @Size(min = 3, max = 120) String name,
    @NotNull @Min(CourseLimits.MIN_WORKLOAD_HOURS) @Max(CourseLimits.MAX_WORKLOAD_HOURS)
        Integer workloadHours,
    @NotNull @Min(CourseLimits.MIN_CAPACITY) @Max(CourseLimits.MAX_CAPACITY) Integer capacity) {}
