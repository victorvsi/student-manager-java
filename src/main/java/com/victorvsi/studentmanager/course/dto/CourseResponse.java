package com.victorvsi.studentmanager.course.dto;

import com.victorvsi.studentmanager.course.Course;

public record CourseResponse(Long id, String code, String name, int workloadHours, int capacity) {

  public static CourseResponse from(Course course) {
    return new CourseResponse(
        course.getId(),
        course.getCode(),
        course.getName(),
        course.getWorkloadHours(),
        course.getCapacity());
  }
}
