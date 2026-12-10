package com.victorvsi.studentmanager.enrollment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Changed only through {@link Enrollment}, which enforces the grading rules. */
@Entity
@Table(name = "grades")
public class Grade {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "enrollment_id", nullable = false, updatable = false)
  private Enrollment enrollment;

  @Column(nullable = false, length = 40, updatable = false)
  private String assessment;

  @Column(nullable = false, precision = 4, scale = 2)
  private BigDecimal score;

  @Column(nullable = false)
  private int weight;

  protected Grade() {}

  Grade(Enrollment enrollment, String assessment, BigDecimal score, int weight) {
    this.enrollment = enrollment;
    this.assessment = assessment;
    change(score, weight);
  }

  void change(BigDecimal score, int weight) {
    this.score = score;
    this.weight = weight;
  }

  boolean isFor(String otherAssessment) {
    return assessment.equalsIgnoreCase(otherAssessment);
  }

  WeightedScore toWeightedScore() {
    return new WeightedScore(score, weight);
  }

  public Long getId() {
    return id;
  }

  public String getAssessment() {
    return assessment;
  }

  public BigDecimal getScore() {
    return score;
  }

  public int getWeight() {
    return weight;
  }
}
