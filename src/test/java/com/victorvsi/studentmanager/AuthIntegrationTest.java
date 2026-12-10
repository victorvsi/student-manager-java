package com.victorvsi.studentmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthIntegrationTest {

  private static final String SECRETARY = "secretary";
  private static final String SECRETARY_PASSWORD = "test-secretary-password";
  private static final AtomicInteger SEQUENCE = new AtomicInteger();

  @Autowired private MockMvc mockMvc;

  @Test
  void protectedEndpointRequiresToken() throws Exception {
    mockMvc.perform(get("/api/students")).andExpect(status().isUnauthorized());
  }

  @Test
  void healthCheckAndApiDocsArePublic() throws Exception {
    mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
  }

  @Test
  void apiDocsDeclareBearerJwtSoSwaggerUiCanAuthorize() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(jsonPath("$.components.securitySchemes.bearer-jwt.scheme").value("bearer"))
        .andExpect(jsonPath("$.security[0].bearer-jwt").isArray());
  }

  @Test
  void apiDocsShowLoginAsPublic() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty());
  }

  @Test
  void wrongPasswordIsRejectedWithoutRevealingWhichFieldFailed() throws Exception {
    login(SECRETARY, "wrong-password")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    login("nobody", "wrong-password")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Invalid username or password"));
  }

  @Test
  void tokenFromLoginGrantsAccess() throws Exception {
    login(SECRETARY, SECRETARY_PASSWORD)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.expiresIn").isNumber());

    mockMvc
        .perform(get("/api/students").header(HttpHeaders.AUTHORIZATION, bearer(secretaryToken())))
        .andExpect(status().isOk());
  }

  @Test
  void tokenCarriesOnlyTheUserRole() throws Exception {
    String payload = secretaryToken().split("\\.")[1];
    String claims = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);

    List<String> roles = JsonPath.read(claims, "$.roles");
    assertThat(roles).containsExactly("SECRETARY");
  }

  @Test
  void tamperedTokenIsRejected() throws Exception {
    String token = secretaryToken();
    String tampered = token.substring(0, token.length() - 2) + "xx";

    mockMvc
        .perform(get("/api/students").header(HttpHeaders.AUTHORIZATION, bearer(tampered)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void teacherCanReadButCannotManageStudents() throws Exception {
    String teacherToken = createUserAndLogin("TEACHER");

    mockMvc
        .perform(get("/api/students").header(HttpHeaders.AUTHORIZATION, bearer(teacherToken)))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/students")
                .header(HttpHeaders.AUTHORIZATION, bearer(teacherToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"Ana Souza\",\"email\":\"ana@x.com\",\"birthDate\":\"2000-01-01\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void onlyTeachersPostGrades() throws Exception {
    String grade = "{\"assessment\":\"P1\",\"score\":8,\"weight\":1}";

    mockMvc
        .perform(
            post("/api/enrollments/999999/grades")
                .header(HttpHeaders.AUTHORIZATION, bearer(secretaryToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(grade))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            post("/api/enrollments/999999/grades")
                .header(HttpHeaders.AUTHORIZATION, bearer(createUserAndLogin("TEACHER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(grade))
        .andExpect(status().isNotFound());
  }

  @Test
  void createdUserResponseNeverContainsThePassword() throws Exception {
    createUser("user%d".formatted(SEQUENCE.incrementAndGet()), "TEACHER")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("TEACHER"))
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(jsonPath("$.passwordHash").doesNotExist());
  }

  @Test
  void passwordOverBcryptByteLimitIsAValidationError() throws Exception {
    // 40 characters, but 80 bytes in UTF-8: over BCrypt's 72-byte limit.
    String password = "é".repeat(40);

    mockMvc
        .perform(
            post("/api/users")
                .header(HttpHeaders.AUTHORIZATION, bearer(secretaryToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"username\":\"accents\",\"password\":\"%s\",\"role\":\"TEACHER\"}"
                        .formatted(password)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.password").exists());
  }

  @Test
  void duplicateUsernameIsAConflict() throws Exception {
    createUser(SECRETARY, "TEACHER").andExpect(status().isConflict());
  }

  @Test
  void teacherCannotCreateUsers() throws Exception {
    mockMvc
        .perform(
            post("/api/users")
                .header(HttpHeaders.AUTHORIZATION, bearer(createUserAndLogin("TEACHER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(userJson("intruder", "TEACHER")))
        .andExpect(status().isForbidden());
  }

  private String createUserAndLogin(String role) throws Exception {
    String username = "user%d".formatted(SEQUENCE.incrementAndGet());
    createUser(username, role).andExpect(status().isCreated());
    return tokenOf(login(username, passwordFor(username)));
  }

  private ResultActions createUser(String username, String role) throws Exception {
    return mockMvc.perform(
        post("/api/users")
            .header(HttpHeaders.AUTHORIZATION, bearer(secretaryToken()))
            .contentType(MediaType.APPLICATION_JSON)
            .content(userJson(username, role)));
  }

  private String secretaryToken() throws Exception {
    return tokenOf(login(SECRETARY, SECRETARY_PASSWORD));
  }

  private ResultActions login(String username, String password) throws Exception {
    return mockMvc.perform(
        post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
  }

  private static String tokenOf(ResultActions login) throws Exception {
    return JsonPath.read(login.andReturn().getResponse().getContentAsString(), "$.accessToken");
  }

  private static String userJson(String username, String role) {
    return "{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"%s\"}"
        .formatted(username, passwordFor(username), role);
  }

  private static String passwordFor(String username) {
    return username + "-strong-password";
  }

  private static String bearer(String token) {
    return "Bearer " + token;
  }
}
