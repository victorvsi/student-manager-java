package com.victorvsi.studentmanager.user;

import com.victorvsi.studentmanager.shared.ConflictException;
import com.victorvsi.studentmanager.user.dto.UserRequest;
import com.victorvsi.studentmanager.user.dto.UserResponse;
import java.time.Clock;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService implements UserDetailsService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final Clock clock;

  public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.clock = clock;
  }

  @Transactional
  public UserResponse create(UserRequest request) {
    var username = AppUser.normalizeUsername(request.username());
    if (userRepository.existsByUsername(username)) {
      throw new ConflictException("A user with this username already exists");
    }
    var user =
        new AppUser(
            username, passwordEncoder.encode(request.password()), request.role(), clock.instant());
    return UserResponse.from(userRepository.save(user));
  }

  public boolean hasAnyUser() {
    return userRepository.count() > 0;
  }

  @Override
  public UserDetails loadUserByUsername(String username) {
    var user =
        userRepository
            .findByUsername(AppUser.normalizeUsername(username))
            .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    return User.withUsername(user.getUsername())
        .password(user.getPasswordHash())
        .roles(user.getRole().name())
        .disabled(!user.isActive())
        .build();
  }
}
