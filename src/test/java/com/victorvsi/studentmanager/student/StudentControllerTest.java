package com.victorvsi.studentmanager.student;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.studentmanager.shared.ResourceNotFoundException;
import com.victorvsi.studentmanager.student.dto.StudentRequest;
import com.victorvsi.studentmanager.student.dto.StudentResponse;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StudentController.class)
// Validation and error format only; access rules are tested in AuthIntegrationTest.
@AutoConfigureMockMvc(addFilters = false)
class StudentControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private StudentService studentService;

  @Test
  void createReturns201WithLocationHeader() throws Exception {
    var request = new StudentRequest("Ana Souza", "ana@example.com", LocalDate.of(2000, 1, 1));
    when(studentService.create(request))
        .thenReturn(
            new StudentResponse(
                7L,
                "2026000001",
                "Ana Souza",
                "ana@example.com",
                LocalDate.of(2000, 1, 1),
                true,
                Instant.parse("2026-03-01T10:00:00Z")));

    mockMvc
        .perform(
            post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "Ana Souza", "email": "ana@example.com", "birthDate": "2000-01-01"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/api/students/7"))
        .andExpect(jsonPath("$.registrationNumber").value("2026000001"));
  }

  @Test
  void invalidPayloadReturns400ProblemDetailWithFieldErrors() throws Exception {
    mockMvc
        .perform(
            post("/api/students")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "", "email": "not-an-email", "birthDate": "2999-01-01"}
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Validation failed"))
        .andExpect(jsonPath("$.errors.name").exists())
        .andExpect(jsonPath("$.errors.email").exists())
        .andExpect(jsonPath("$.errors.birthDate").exists());
    verifyNoInteractions(studentService);
  }

  @Test
  void unknownStudentReturns404ProblemDetail() throws Exception {
    when(studentService.findById(99L)).thenThrow(new ResourceNotFoundException("Student", 99L));

    mockMvc
        .perform(get("/api/students/99"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.detail").value("Student not found: id=99"));
  }

  @Test
  void unexpectedErrorDoesNotLeakInternalDetails() throws Exception {
    when(studentService.findById(1L)).thenThrow(new IllegalStateException("db password=secret"));

    mockMvc
        .perform(get("/api/students/1"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
  }
}
