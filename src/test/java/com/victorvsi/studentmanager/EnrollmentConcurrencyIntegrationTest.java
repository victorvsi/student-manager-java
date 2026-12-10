package com.victorvsi.studentmanager;

import static org.assertj.core.api.Assertions.assertThat;

import com.victorvsi.studentmanager.course.CourseService;
import com.victorvsi.studentmanager.course.dto.CourseRequest;
import com.victorvsi.studentmanager.enrollment.EnrollmentRepository;
import com.victorvsi.studentmanager.enrollment.EnrollmentService;
import com.victorvsi.studentmanager.enrollment.EnrollmentStatus;
import com.victorvsi.studentmanager.enrollment.dto.EnrollmentRequest;
import com.victorvsi.studentmanager.shared.BusinessRuleException;
import com.victorvsi.studentmanager.student.StudentService;
import com.victorvsi.studentmanager.student.dto.StudentRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EnrollmentConcurrencyIntegrationTest {

  // Below the Hikari pool size (10): every contender must hold a connection at the same time.
  private static final int CONTENDERS = 8;
  private static final long TIMEOUT_SECONDS = 30;

  @Autowired private EnrollmentService enrollmentService;
  @Autowired private StudentService studentService;
  @Autowired private CourseService courseService;
  @Autowired private EnrollmentRepository enrollmentRepository;

  private enum Outcome {
    ENROLLED,
    COURSE_FULL
  }

  @Test
  void onlyOneOfManySimultaneousEnrollmentsTakesTheLastSeat() throws Exception {
    var course = courseService.create(new CourseRequest("RCE001", "Last Seat Race", 10, 1));
    var studentIds =
        IntStream.range(0, CONTENDERS)
            .mapToObj(i ->
                studentService
                    .create(
                        new StudentRequest(
                            "Contender " + i,
                            "contender%d@example.com".formatted(i),
                            LocalDate.of(2000, 1, 1)))
                    .id())
            .toList();
    var startGate = new CountDownLatch(1);

    List<Outcome> outcomes = new ArrayList<>();
    try (var executor = Executors.newFixedThreadPool(CONTENDERS)) {
      List<Future<Outcome>> futures = new ArrayList<>();
      for (Long studentId : studentIds) {
        futures.add(executor.submit(enrollAfter(startGate, studentId, course.id())));
      }
      startGate.countDown();
      for (Future<Outcome> future : futures) {
        outcomes.add(future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
      }
    }

    assertThat(outcomes).containsOnlyOnce(Outcome.ENROLLED);
    assertThat(outcomes).filteredOn(Outcome.COURSE_FULL::equals).hasSize(CONTENDERS - 1);
    assertThat(enrollmentRepository.countByCourseIdAndStatus(course.id(), EnrollmentStatus.ACTIVE))
        .isEqualTo(1);
  }

  private Callable<Outcome> enrollAfter(CountDownLatch startGate, Long studentId, Long courseId) {
    return () -> {
      startGate.await();
      try {
        enrollmentService.enroll(new EnrollmentRequest(studentId, courseId));
        return Outcome.ENROLLED;
      } catch (BusinessRuleException courseFull) {
        return Outcome.COURSE_FULL;
      }
    };
  }
}
