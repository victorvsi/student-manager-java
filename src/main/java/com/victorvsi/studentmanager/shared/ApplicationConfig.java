package com.victorvsi.studentmanager.shared;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ApplicationConfig {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  OpenAPI studentManagerOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Student Manager API")
                .version("v1")
                .description(
                    "Students, courses, enrollments, grades and academic status management."));
  }
}
