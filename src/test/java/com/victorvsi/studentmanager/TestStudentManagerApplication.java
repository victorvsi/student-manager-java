package com.victorvsi.studentmanager;

import org.springframework.boot.SpringApplication;

public class TestStudentManagerApplication {

  public static void main(String[] args) {
    SpringApplication.from(StudentManagerApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
