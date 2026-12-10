package com.victorvsi.studentmanager.enrollment;

/** Only {@link #ACTIVE} enrollments accept grades. */
public enum EnrollmentStatus {
  ACTIVE,
  CANCELLED,
  COMPLETED
}
