package com.victorvsi.studentmanager.enrollment;

import com.victorvsi.studentmanager.course.Course;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.shared.ResourceNotFoundException;
import com.victorvsi.studentmanager.student.Student;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A student's registration in a course. Aggregate root for its grades: every grade change goes
 * through this class, which enforces that only active enrollments can be graded.
 */
@Entity
@Table(name = "enrollments")
public class Enrollment {

  private static final String GRADE_RESOURCE = "Grade";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "student_id", nullable = false, updatable = false)
  private Student student;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "course_id", nullable = false, updatable = false)
  private Course course;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private EnrollmentStatus status;

  @Column(name = "enrolled_at", nullable = false, updatable = false)
  private Instant enrolledAt;

  @Column(name = "closed_at")
  private Instant closedAt;

  @OneToMany(mappedBy = "enrollment", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("id")
  private List<Grade> grades = new ArrayList<>();

  protected Enrollment() {}

  public Enrollment(Student student, Course course, Instant enrolledAt) {
    this.student = student;
    this.course = course;
    this.enrolledAt = enrolledAt;
    this.status = EnrollmentStatus.ACTIVE;
  }

  public Grade addGrade(String assessment, BigDecimal score, int weight) {
    requireActive();
    var normalized = assessment.trim();
    grades.stream()
        .filter(grade -> grade.isFor(normalized))
        .findFirst()
        .ifPresent(existing -> {
          throw new BusinessRuleException(
              "Assessment %s already has a grade in this enrollment"
                  .formatted(existing.getAssessment()));
        });
    var grade = new Grade(this, normalized, score, weight);
    grades.add(grade);
    return grade;
  }

  public Grade changeGrade(Long gradeId, BigDecimal score, int weight) {
    requireActive();
    var grade = findGrade(gradeId);
    grade.change(score, weight);
    return grade;
  }

  public void removeGrade(Long gradeId) {
    requireActive();
    grades.remove(findGrade(gradeId));
  }

  public void cancel(Instant when) {
    requireActive();
    close(EnrollmentStatus.CANCELLED, when);
  }

  public void complete(Instant when) {
    requireActive();
    if (grades.isEmpty()) {
      throw new BusinessRuleException("An enrollment cannot be completed without grades");
    }
    close(EnrollmentStatus.COMPLETED, when);
  }

  public Optional<BigDecimal> average() {
    return AcademicStatusCalculator.weightedAverage(weightedScores());
  }

  public AcademicStatus academicStatus() {
    return AcademicStatusCalculator.evaluate(status, weightedScores());
  }

  private List<WeightedScore> weightedScores() {
    return grades.stream().map(Grade::toWeightedScore).toList();
  }

  private void close(EnrollmentStatus finalStatus, Instant when) {
    this.status = finalStatus;
    this.closedAt = when;
  }

  private void requireActive() {
    if (status != EnrollmentStatus.ACTIVE) {
      throw new BusinessRuleException("Enrollment is not active (status: %s)".formatted(status));
    }
  }

  private Grade findGrade(Long gradeId) {
    return grades.stream()
        .filter(grade -> gradeId.equals(grade.getId()))
        .findFirst()
        .orElseThrow(() -> new ResourceNotFoundException(GRADE_RESOURCE, gradeId));
  }

  public Long getId() {
    return id;
  }

  public Student getStudent() {
    return student;
  }

  public Course getCourse() {
    return course;
  }

  public EnrollmentStatus getStatus() {
    return status;
  }

  public Instant getEnrolledAt() {
    return enrolledAt;
  }

  public Instant getClosedAt() {
    return closedAt;
  }

  public List<Grade> getGrades() {
    return List.copyOf(grades);
  }
}
