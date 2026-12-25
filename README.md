<div align="center">

# Student Manager

REST API for academic management, built with Java, Spring Boot and PostgreSQL: students, courses, enrollments, weighted grades and academic status.

[![CI](https://github.com/victorvsi/student-manager-java/actions/workflows/ci.yml/badge.svg)](https://github.com/victorvsi/student-manager-java/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-25-0A84FF)](https://openjdk.org/projects/jdk/25/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-0A84FF)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-0A84FF)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/license-MIT-0A84FF)](LICENSE)

</div>

## Overview

Student Manager is the backend of a school office. The secretary registers students and courses and manages enrollments, teachers record grades, and the API calculates the average and the academic status of each enrollment.

## Features

- Students with generated registration numbers, logical deletion, pagination and sorting.
- Courses with a unique code and a limited number of seats.
- Enrollments that can be cancelled or completed, with the history preserved.
- Weighted grades, and an academic record per student.
- JWT authentication with separate permissions for secretaries and teachers.
- Validation and business errors in the Problem Details format (RFC 9457).
- Interactive documentation with Swagger UI.

## Demo

<div align="center">

<img src="docs/media/demo.gif" alt="Authenticated teacher recording a student's grade in Swagger UI" width="800">

Teacher recording a grade in Swagger UI

</div>

## Business rules

- A student has at most one active enrollment per course, and inactive students cannot enroll.
- Active enrollments never exceed the course capacity, even with simultaneous requests.
- Only active enrollments accept grade changes. Each assessment has one score from 0 to 10 and a weight from 1 to 10.
- An enrollment needs at least one grade to be completed. Cancelled and completed enrollments cannot be reopened.
- Students with active enrollments cannot be deactivated, and courses with any enrollment cannot be deleted.

The academic status is calculated from the enrollment status and the weighted average, and is not stored:

| Enrollment | Weighted average | Academic status |
|---|---|---|
| `ACTIVE` | Any | `IN_PROGRESS` |
| `CANCELLED` | Any | `CANCELLED` |
| `COMPLETED` | 7.00 or higher | `APPROVED` |
| `COMPLETED` | 5.00 to 6.99 | `RECOVERY` |
| `COMPLETED` | Below 5.00 | `FAILED` |

## Tech stack

| Category | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.2 (Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation) |
| API documentation | springdoc-openapi 3.2 |
| Database | PostgreSQL 18, Flyway |
| Build | Maven (wrapper), Spotless, JaCoCo |
| Infrastructure | Docker Compose, GitHub Actions |
| Testing | JUnit, Mockito, Testcontainers |

## Architecture

A single Spring Boot application with one PostgreSQL database, organized in packages by feature. Services coordinate transactions and row locks, entities enforce the enrollment and grade rules, and database constraints enforce uniqueness and value ranges again.

<div align="center">

<img src="docs/media/database.png" alt="Data model with students, courses, enrollments, grades and users" width="800">

Data model, main columns

</div>

The reasons behind the main choices are in the [architecture decision records](docs/adr/README.md).

## Requirements

- Git
- Docker with Compose v2
- JDK 25, only to run the tests or the application outside Docker

## Installation

```bash
git clone https://github.com/victorvsi/student-manager-java.git
cd student-manager-java
cp .env.example .env
```

Edit `.env` and set `POSTGRES_PASSWORD`, `JWT_SECRET` and `BOOTSTRAP_PASSWORD`. Then start the API and the database:

```bash
docker compose up -d --build --wait
```

The API is published on `127.0.0.1:8080`.

## Configuration

Compose reads these variables from `.env` in the project root.

| Variable | Description | Required | Default |
|---|---|---|---|
| `POSTGRES_PASSWORD` | Database password | Yes | — |
| `JWT_SECRET` | Token signing key, at least 32 characters | Yes | — |
| `BOOTSTRAP_PASSWORD` | Password of the first secretary, at least 12 characters | Yes | — |
| `BOOTSTRAP_USERNAME` | Username of the first secretary | No | `secretary` |
| `POSTGRES_DB` | Database name | No | `student_manager` |
| `POSTGRES_USER` | Database user | No | `student_manager` |
| `APP_PORT` | Port published on `127.0.0.1` | No | `8080` |

The first secretary account is created only when the database has no users.

## Usage

The API is documented interactively at `http://localhost:8080/swagger-ui.html`. To call protected endpoints there, log in with `POST /api/auth/login` and paste the `accessToken` in **Authorize**.

The same flow in Bash, with [jq](https://jqlang.org/). Log in as the secretary and create a teacher:

```bash
API=http://localhost:8080/api

SECRETARY=$(curl -s $API/auth/login -H 'Content-Type: application/json' \
  -d '{"username": "secretary", "password": "<your-bootstrap-password>"}' | jq -r .accessToken)

curl -X POST $API/users -H "Authorization: Bearer $SECRETARY" -H 'Content-Type: application/json' \
  -d '{"username": "teacher", "password": "<teacher-password>", "role": "TEACHER"}'
```

Register a student and a course, then enroll the student. On an empty database, all three receive the id `1`:

```bash
curl -X POST $API/students -H "Authorization: Bearer $SECRETARY" -H 'Content-Type: application/json' \
  -d '{"name": "Ana Souza", "email": "ana@example.com", "birthDate": "2004-03-15"}'

curl -X POST $API/courses -H "Authorization: Bearer $SECRETARY" -H 'Content-Type: application/json' \
  -d '{"code": "JAV101", "name": "Java Fundamentals", "workloadHours": 60, "capacity": 30}'

curl -X POST $API/enrollments -H "Authorization: Bearer $SECRETARY" -H 'Content-Type: application/json' \
  -d '{"studentId": 1, "courseId": 1}'
```

Record two grades as the teacher, complete the enrollment as the secretary and read the academic record:

```bash
TEACHER=$(curl -s $API/auth/login -H 'Content-Type: application/json' \
  -d '{"username": "teacher", "password": "<teacher-password>"}' | jq -r .accessToken)

curl -X POST $API/enrollments/1/grades -H "Authorization: Bearer $TEACHER" -H 'Content-Type: application/json' \
  -d '{"assessment": "P1", "score": 8.5, "weight": 2}'

curl -X POST $API/enrollments/1/grades -H "Authorization: Bearer $TEACHER" -H 'Content-Type: application/json' \
  -d '{"assessment": "P2", "score": 6.0, "weight": 3}'

curl -X POST $API/enrollments/1/complete -H "Authorization: Bearer $SECRETARY"

curl $API/students/1/academic-record -H "Authorization: Bearer $SECRETARY"
```

The average is (8.5 × 2 + 6.0 × 3) / 5 = 7.00:

```json
{
  "studentId": 1,
  "registrationNumber": "2026000001",
  "studentName": "Ana Souza",
  "enrollments": [
    {
      "enrollmentId": 1,
      "courseCode": "JAV101",
      "courseName": "Java Fundamentals",
      "status": "COMPLETED",
      "average": 7.00,
      "academicStatus": "APPROVED"
    }
  ]
}
```

Another grade in this enrollment is rejected with `422`:

```json
{
  "detail": "Enrollment is not active (status: COMPLETED)",
  "status": 422,
  "title": "Business rule violation"
}
```

## API reference

All endpoints are under `/api`. The OpenAPI document is served at `/v3/api-docs`.

| Method | Path | Description | Access |
|---|---|---|---|
| `POST` | `/auth/login` | Exchange username and password for a token | Public |
| `POST` | `/users` | Create a secretary or teacher account | Secretary |
| `POST` | `/students` | Register a student | Secretary |
| `GET` | `/students` | List students, with an optional `active` filter | Both |
| `GET` | `/students/{id}` | Get a student | Both |
| `PUT` | `/students/{id}` | Update a student | Secretary |
| `DELETE` | `/students/{id}` | Deactivate a student | Secretary |
| `GET` | `/students/{id}/academic-record` | Average and status of every enrollment of a student | Both |
| `POST` | `/courses` | Create a course | Secretary |
| `GET` | `/courses` | List courses | Both |
| `GET` | `/courses/{id}` | Get a course | Both |
| `PUT` | `/courses/{id}` | Update a course, except its code | Secretary |
| `DELETE` | `/courses/{id}` | Delete a course without enrollments | Secretary |
| `POST` | `/enrollments` | Enroll a student in a course | Secretary |
| `GET` | `/enrollments/{id}` | Get an enrollment with grades, average and status | Both |
| `POST` | `/enrollments/{id}/cancel` | Cancel an enrollment | Secretary |
| `POST` | `/enrollments/{id}/complete` | Complete an enrollment | Secretary |
| `POST` | `/enrollments/{id}/grades` | Record a grade | Teacher |
| `PUT` | `/enrollments/{id}/grades/{gradeId}` | Change a score and its weight | Teacher |
| `DELETE` | `/enrollments/{id}/grades/{gradeId}` | Remove a grade | Teacher |

Lists accept `page` (from 0), `size` (up to 100, default 10) and `sort`, such as `sort=name,desc`.

### Errors

| Status | Meaning |
|---|---|
| `400` | Invalid request; `errors` lists the invalid fields |
| `401` | Wrong credentials, or missing, invalid or expired token |
| `403` | The role does not allow the operation |
| `404` | Resource not found |
| `409` | Duplicate email, course code, username or active enrollment |
| `422` | Business rule violation |

## Testing

```bash
./mvnw verify
```

| Type | Validates |
|---|---|
| Unit tests (JUnit, Mockito) | Average and status calculation, enrollment and grade rules, services, token settings |
| Controller tests (`@WebMvcTest`) | Request validation, status codes and Problem Details responses |
| Integration tests (Testcontainers) | Academic flow, authentication and permissions, and simultaneous enrollments against PostgreSQL 18 |

Docker must be running for the integration tests. The build also fails when the code is not formatted or when line coverage is below 80%. GitHub Actions runs the same build on every pull request and on `main`.

## Development

```bash
./mvnw spring-boot:test-run   # API with a disposable PostgreSQL container
./mvnw spotless:apply         # format the code
```

`test-run` needs no `.env`. Its login is `secretary` with the password `test-secretary-password`.

## Project structure

```text
src/main/java/com/victorvsi/studentmanager/
├── auth/              Login, token issuing, access rules
├── user/              Secretary and teacher accounts
├── student/           Student registration
├── course/            Courses and seats
├── enrollment/        Enrollments, grades and academic status
└── shared/            Error handling and pagination
src/main/resources/
├── application.properties
└── db/migration/      Flyway migrations
docs/
├── adr/               Architecture decision records
└── media/             Demo and data model
.github/workflows/     Continuous integration
compose.yaml           API and PostgreSQL
```

## Known limitations

- Tokens cannot be revoked before they expire, after one hour by default.
- Accounts can only be created: there is no endpoint to list, change or deactivate them.
- Login attempts are not rate limited.
- Enrollments cannot be listed by course or filtered by academic status.
- Responses to a missing or invalid token (`401`) and to an insufficient role (`403`) have no body.

## License

Licensed under the [MIT License](LICENSE).

## Author

<div align="center">

[![VictorVSI on GitHub](https://img.shields.io/badge/GitHub-VictorVSI-0A84FF?logo=github&logoColor=white)](https://github.com/victorvsi)

</div>
