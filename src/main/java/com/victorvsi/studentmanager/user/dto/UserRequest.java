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
    @NotBlank @Size(min = UserRequest.MIN_PASSWORD_LENGTH) String password,
    @NotNull Role role) {

  public static final int MIN_PASSWORD_LENGTH = 12;
}
