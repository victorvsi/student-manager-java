package com.victorvsi.studentmanager.shared;

import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Translates exceptions into RFC 9457 problem details. Domain messages are safe to show; anything
 * unexpected is logged in full and answered with a generic message.
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(ResourceNotFoundException.class)
  ProblemDetail handleNotFound(ResourceNotFoundException ex) {
    return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
  }

  @ExceptionHandler(ConflictException.class)
  ProblemDetail handleConflict(ConflictException ex) {
    return problem(HttpStatus.CONFLICT, "Conflict", ex.getMessage());
  }

  @ExceptionHandler(BusinessRuleException.class)
  ProblemDetail handleBusinessRule(BusinessRuleException ex) {
    return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Business rule violation", ex.getMessage());
  }

  /** Last line of defence when a concurrent request wins a unique-constraint race. */
  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
    // Log only the constraint name: the database message may contain personal data.
    var constraint =
        ex.getCause() instanceof ConstraintViolationException violation
            ? violation.getConstraintName()
            : "unknown";
    log.warn("Data integrity violation on constraint {}", constraint);
    return problem(
        HttpStatus.CONFLICT, "Conflict", "The request conflicts with the current state of data");
  }

  @ExceptionHandler(PropertyReferenceException.class)
  ProblemDetail handleInvalidSort(PropertyReferenceException ex) {
    return problem(
        HttpStatus.BAD_REQUEST,
        "Invalid sort property",
        "Unknown property '%s'".formatted(ex.getPropertyName()));
  }

  /** Spring Data may wrap an invalid sort property while translating repository exceptions. */
  @ExceptionHandler(InvalidDataAccessApiUsageException.class)
  ProblemDetail handleInvalidDataAccessUsage(InvalidDataAccessApiUsageException ex) {
    if (ex.getCause() instanceof PropertyReferenceException invalidSort) {
      return handleInvalidSort(invalidSort);
    }
    return handleUnexpected(ex);
  }

  /** Same answer for unknown user, wrong password and disabled account: no user enumeration. */
  @ExceptionHandler(AuthenticationException.class)
  ProblemDetail handleAuthentication(AuthenticationException ex) {
    return problem(
        HttpStatus.UNAUTHORIZED, "Authentication failed", "Invalid username or password");
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception ex) {
    log.error("Unexpected error", ex);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", "An unexpected error occurred");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    Map<String, String> errors = new LinkedHashMap<>();
    for (FieldError error : ex.getBindingResult().getFieldErrors()) {
      errors.putIfAbsent(error.getField(), error.getDefaultMessage());
    }
    var body = problem(HttpStatus.BAD_REQUEST, "Validation failed", "Request has invalid fields");
    body.setProperty("errors", errors);
    return ResponseEntity.badRequest().body(body);
  }

  private static ProblemDetail problem(HttpStatus status, String title, String detail) {
    var problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    return problem;
  }
}
