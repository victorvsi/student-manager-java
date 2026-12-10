package com.victorvsi.studentmanager.shared;

/** A valid request breaks a business rule (full course, inactive student). HTTP 422. */
public class BusinessRuleException extends RuntimeException {

  public BusinessRuleException(String message) {
    super(message);
  }
}
