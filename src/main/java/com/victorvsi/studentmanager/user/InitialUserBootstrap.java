package com.victorvsi.studentmanager.user;

import com.victorvsi.studentmanager.user.dto.MaxUtf8Bytes;
import com.victorvsi.studentmanager.user.dto.UserRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Without a first account nobody could log in to create the others, so an empty database gets a
 * SECRETARY from BOOTSTRAP_USERNAME and BOOTSTRAP_PASSWORD.
 */
@Component
class InitialUserBootstrap implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(InitialUserBootstrap.class);

  private final UserService userService;
  private final String username;
  private final String password;

  InitialUserBootstrap(
      UserService userService,
      @Value("${app.bootstrap.username:}") String username,
      @Value("${app.bootstrap.password:}") String password) {
    this.userService = userService;
    this.username = username;
    this.password = password;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (userService.hasAnyUser()) {
      return;
    }
    if (username.isBlank() || password.isBlank()) {
      log.warn(
          "No users exist and BOOTSTRAP_USERNAME/BOOTSTRAP_PASSWORD are not set: nobody can log in");
      return;
    }
    if (password.length() < UserRequest.MIN_PASSWORD_LENGTH
        || !MaxUtf8Bytes.Validator.fits(password, UserRequest.BCRYPT_MAX_BYTES)) {
      throw new IllegalStateException(
          "BOOTSTRAP_PASSWORD must have at least %d characters and at most %d bytes"
              .formatted(UserRequest.MIN_PASSWORD_LENGTH, UserRequest.BCRYPT_MAX_BYTES));
    }
    userService.create(new UserRequest(username, password, Role.SECRETARY));
    log.info("Created initial SECRETARY user '{}'", username);
  }
}
