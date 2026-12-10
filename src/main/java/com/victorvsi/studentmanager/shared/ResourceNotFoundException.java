package com.victorvsi.studentmanager.shared;

public class ResourceNotFoundException extends RuntimeException {

  public ResourceNotFoundException(String resource, Long id) {
    super("%s not found: id=%d".formatted(resource, id));
  }
}
