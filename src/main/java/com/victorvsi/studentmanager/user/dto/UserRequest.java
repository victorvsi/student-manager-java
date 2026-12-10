package com.victorvsi.studentmanager.user.dto;

import com.victorvsi.studentmanager.user.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRequest(
    @NotBlank
        @Pattern(
            regexp = "^[A-Za-z0-9._-]{3,50}$",
            message = "must be 3 to 50 letters, digits, dots, dashes or underscores")
        String username,
    // BCrypt rejects passwords over 72 bytes; accented characters take 2 bytes each.
    @NotBlank
        @Size(min = UserRequest.MIN_PASSWORD_LENGTH)
        @MaxUtf8Bytes(UserRequest.BCRYPT_MAX_BYTES)
        String password,
    @NotNull Role role) {

  public static final int MIN_PASSWORD_LENGTH = 12;
  public static final int BCRYPT_MAX_BYTES = 72;
}
