package com.victorvsi.studentmanager.user.dto;

import com.victorvsi.studentmanager.user.AppUser;
import com.victorvsi.studentmanager.user.Role;
import java.time.Instant;

public record UserResponse(Long id, String username, Role role, boolean active, Instant createdAt) {

  public static UserResponse from(AppUser user) {
    return new UserResponse(
        user.getId(), user.getUsername(), user.getRole(), user.isActive(), user.getCreatedAt());
  }
}
