package com.victorvsi.studentmanager.enrollment.dto;

import com.victorvsi.studentmanager.enrollment.Grade;
import java.math.BigDecimal;

public record GradeResponse(Long id, String assessment, BigDecimal score, int weight) {

  public static GradeResponse from(Grade grade) {
    return new GradeResponse(
        grade.getId(), grade.getAssessment(), grade.getScore(), grade.getWeight());
  }
}
