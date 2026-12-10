package com.victorvsi.studentmanager.shared;

/** The request collides with existing data (duplicate e-mail, code, enrollment). HTTP 409. */
public class ConflictException extends RuntimeException {

  public ConflictException(String message) {
    super(message);
  }
}
