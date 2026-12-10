package com.victorvsi.studentmanager.course;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;

@Entity
@Table(name = "courses")
public class Course {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, updatable = false, length = 6)
  private String code;

  @Column(nullable = false, length = 120)
  private String name;

  @Column(name = "workload_hours", nullable = false)
  private int workloadHours;

  @Column(nullable = false)
  private int capacity;

  protected Course() {}

  public Course(String code, String name, int workloadHours, int capacity) {
    this.code = normalizeCode(code);
    updateDetails(name, workloadHours, capacity);
  }

  public static String normalizeCode(String code) {
    return code.trim().toUpperCase(Locale.ROOT);
  }

  public void updateDetails(String name, int workloadHours, int capacity) {
    this.name = name.trim();
    this.workloadHours = workloadHours;
    this.capacity = capacity;
  }

  public boolean hasSeatsFor(long activeEnrollments) {
    return activeEnrollments < capacity;
  }

  public Long getId() {
    return id;
  }

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public int getWorkloadHours() {
    return workloadHours;
  }

  public int getCapacity() {
    return capacity;
  }
}
