package com.victorvsi.studentmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class StudentManagerApiIntegrationTest {

  private static final AtomicInteger SEQUENCE = new AtomicInteger();

  @Autowired private WebApplicationContext context;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    // Every request carries a token with both roles; per-role access is tested in
    // AuthIntegrationTest.
    mockMvc =
        MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .defaultRequest(
                get("/")
                    .with(
                        jwt()
                            .authorities(
                                new SimpleGrantedAuthority("ROLE_SECRETARY"),
                                new SimpleGrantedAuthority("ROLE_TEACHER"))))
            .build();
  }

  @Test
  void fullAcademicFlowFromEnrollmentToApproval() throws Exception {
    long studentId = createStudent();
    long courseId = createCourse(30);
    long enrollmentId = enroll(studentId, courseId);

    postJson("/api/enrollments/%d/grades".formatted(enrollmentId), gradeJson("P1", "6.00", 1))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.academicStatus").value("IN_PROGRESS"));
    postJson("/api/enrollments/%d/grades".formatted(enrollmentId), gradeJson("P2", "9.00", 2))
        .andExpect(jsonPath("$.average").value(8.0))
        .andExpect(jsonPath("$.grades.length()").value(2));

    mockMvc
        .perform(post("/api/enrollments/%d/complete".formatted(enrollmentId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("COMPLETED"))
        .andExpect(jsonPath("$.academicStatus").value("APPROVED"));

    mockMvc
        .perform(get("/api/students/%d/academic-record".formatted(studentId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.enrollments[0].academicStatus").value("APPROVED"))
        .andExpect(jsonPath("$.enrollments[0].average").value(8.0));
  }

  @Test
  void gradeCanBeCorrectedAndRemovedWhileEnrollmentIsActive() throws Exception {
    long enrollmentId = enroll(createStudent(), createCourse(30));
    String body =
        postJson("/api/enrollments/%d/grades".formatted(enrollmentId), gradeJson("P1", "4.00", 1))
            .andReturn()
            .getResponse()
            .getContentAsString();
    long gradeId = ((Number) JsonPath.read(body, "$.grades[0].id")).longValue();

    mockMvc
        .perform(
            put("/api/enrollments/%d/grades/%d".formatted(enrollmentId, gradeId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\": 7.50, \"weight\": 2}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.average").value(7.5));

    mockMvc
        .perform(delete("/api/enrollments/%d/grades/%d".formatted(enrollmentId, gradeId)))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/enrollments/%d".formatted(enrollmentId)))
        .andExpect(jsonPath("$.grades.length()").value(0));
  }

  @Test
  void rejectsEnrollmentWhenCourseIsFull() throws Exception {
    long courseId = createCourse(1);
    enroll(createStudent(), courseId);

    postJson("/api/enrollments", enrollmentJson(createStudent(), courseId))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.title").value("Business rule violation"));
  }

  @Test
  void allowsReEnrollmentAfterCancellationButNotTwoActiveOnes() throws Exception {
    long studentId = createStudent();
    long courseId = createCourse(30);
    long first = enroll(studentId, courseId);

    postJson("/api/enrollments", enrollmentJson(studentId, courseId))
        .andExpect(status().isConflict());

    mockMvc
        .perform(post("/api/enrollments/%d/cancel".formatted(first)))
        .andExpect(jsonPath("$.academicStatus").value("CANCELLED"));
    postJson("/api/enrollments", enrollmentJson(studentId, courseId))
        .andExpect(status().isCreated());
  }

  @Test
  void rejectsDuplicateEmailIgnoringCase() throws Exception {
    String email = "dup%d@example.com".formatted(SEQUENCE.incrementAndGet());
    postJson("/api/students", studentJson(email)).andExpect(status().isCreated());

    postJson("/api/students", studentJson(email.toUpperCase())).andExpect(status().isConflict());
  }

  @Test
  void deactivatedStudentDisappearsFromActiveListAndCannotEnroll() throws Exception {
    long studentId = createStudent();

    mockMvc
        .perform(delete("/api/students/%d".formatted(studentId)))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/students/%d".formatted(studentId)))
        .andExpect(jsonPath("$.active").value(false));
    postJson("/api/enrollments", enrollmentJson(studentId, createCourse(30)))
        .andExpect(status().isUnprocessableContent());
  }

  @Test
  void courseWithoutEnrollmentsCanBeDeleted() throws Exception {
    long courseId = createCourse(10);

    mockMvc
        .perform(delete("/api/courses/%d".formatted(courseId)))
        .andExpect(status().isNoContent());
    mockMvc.perform(get("/api/courses/%d".formatted(courseId))).andExpect(status().isNotFound());
  }

  @Test
  void listsArePaginated() throws Exception {
    createStudent();

    mockMvc
        .perform(get("/api/students").param("size", "1").param("active", "true"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.size").value(1))
        .andExpect(jsonPath("$.content.length()").value(1));
  }

  @Test
  void unknownSortPropertyIsAClientError() throws Exception {
    mockMvc
        .perform(get("/api/students").param("sort", "doesNotExist"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Invalid sort property"));
  }

  private long createStudent() throws Exception {
    String email = "student%d@example.com".formatted(SEQUENCE.incrementAndGet());
    return idOf(postJson("/api/students", studentJson(email)).andExpect(status().isCreated()));
  }

  private long createCourse(int capacity) throws Exception {
    String code = "ITG%03d".formatted(SEQUENCE.incrementAndGet());
    String json =
        """
        {"code": "%s", "name": "Integration Course", "workloadHours": 40, "capacity": %d}
        """
            .formatted(code, capacity);
    return idOf(postJson("/api/courses", json).andExpect(status().isCreated()));
  }

  private long enroll(long studentId, long courseId) throws Exception {
    return idOf(
        postJson("/api/enrollments", enrollmentJson(studentId, courseId))
            .andExpect(status().isCreated()));
  }

  private ResultActions postJson(String url, String json) throws Exception {
    return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
  }

  private static long idOf(ResultActions result) throws Exception {
    Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    assertThat(id).isNotNull();
    return id.longValue();
  }

  private static String studentJson(String email) {
    return """
    {"name": "Integration Student", "email": "%s", "birthDate": "2001-05-20"}
    """
        .formatted(email);
  }

  private static String enrollmentJson(long studentId, long courseId) {
    return "{\"studentId\": %d, \"courseId\": %d}".formatted(studentId, courseId);
  }

  private static String gradeJson(String assessment, String score, int weight) {
    return "{\"assessment\": \"%s\", \"score\": %s, \"weight\": %d}"
        .formatted(assessment, score, weight);
  }
}
