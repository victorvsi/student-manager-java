<h1 align="center">Student Manager</h1>

<p align="center">API REST de gestão acadêmica: alunos, cursos, matrículas, notas e situação acadêmica.</p>

<p align="center">
  <img alt="version" src="https://img.shields.io/badge/version-1.0.0-0A84FF">
  <img alt="license" src="https://img.shields.io/badge/license-MIT-0A84FF">
  <img alt="Java" src="https://img.shields.io/badge/Java-25-0A84FF">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring_Boot-4.2-0A84FF">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-18-0A84FF">
  <!-- CI: descomentar depois de publicar o repositório (antes disso o GitHub não tem o workflow e a imagem quebra).
  <img alt="CI" src="https://github.com/victorvsi/student-manager-java/actions/workflows/ci.yml/badge.svg"> -->
</p>

<p align="center"><img src="docs/media/demo.gif" alt="Professor autenticado lança a nota de uma aluna pelo Swagger UI" width="720"></p>

## Instalação

```bash
git clone https://github.com/victorvsi/student-manager-java.git && cd student-manager-java
cp .env.example .env          # defina POSTGRES_PASSWORD, JWT_SECRET e BOOTSTRAP_PASSWORD
docker compose up -d --build  # API em localhost:8080 + PostgreSQL
```

## Uso

```bash
TOKEN=$(curl -s localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"secretary","password":"<BOOTSTRAP_PASSWORD>"}' | jq -r .accessToken)

curl -X POST localhost:8080/api/students -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Tung Tung Tung Sahur","email":"tung@example.com","birthDate":"2000-01-01"}'
```

Toda rota exige um token JWT, obtido em `/api/auth/login`. A secretaria (`SECRETARY`) gerencia alunos, cursos, matrículas e usuários; o professor (`TEACHER`) lança as notas; os dois consultam tudo. A primeira conta de secretaria vem de `BOOTSTRAP_USERNAME`/`BOOTSTRAP_PASSWORD`.

Cada aluno recebe um número de matrícula gerado, é matriculado em cursos com vagas limitadas e recebe notas ponderadas. A situação acadêmica é calculada a partir da média, nunca gravada, e todo erro volta no formato [Problem Details](https://www.rfc-editor.org/rfc/rfc9457).

<p align="center"><img src="docs/media/database.png" alt="Modelo de dados: alunos, cursos, matrículas, notas e usuários" width="720"></p>

```http
POST /api/users                       # secretaria cria a conta do professor
POST /api/courses                     # curso JAV101 com 30 vagas
POST /api/enrollments                 # aluno 1 no curso 1, ainda sem notas
POST /api/enrollments/1/grades        # professor lança P1 = 8.5, peso 2
POST /api/enrollments/1/complete      # secretaria conclui a matrícula
GET  /api/students/1/academic-record  # média 8.50 → APPROVED
```

## Documentação

Todos os endpoints e contratos: `localhost:8080/swagger-ui.html`. Decisões técnicas: [docs/adr](docs/adr/README.md).

## Desenvolvimento

```bash
./mvnw spring-boot:test-run   # API + PostgreSQL descartável; login secretary / test-secretary-password
./mvnw verify                 # testes, formatação e cobertura mínima de 80%
./mvnw spotless:apply         # formata o código
```

Requer JDK 25 e Docker; o Maven vem pelo wrapper. O código fica agrupado por funcionalidade em `student/`, `course/`, `enrollment/`, `user/` e `auth/`, e as migrações em `src/main/resources/db/migration`.

---

<p align="center">MIT © <a href="https://github.com/victorvsi">Victor</a></p>
