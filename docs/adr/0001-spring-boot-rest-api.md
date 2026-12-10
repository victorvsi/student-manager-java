# 0001. Usar Spring Boot 4 com Java 25 e Maven Wrapper

## Status

Aceita em 2026-12-10.

## Contexto

A API expõe por HTTP o cadastro de alunos, cursos, matrículas e notas. Ela precisa de validação de entrada, documentação OpenAPI, migrações de banco e testes de integração.

## Decisão

API REST com Spring Boot 4.2, Java 25 (LTS) e Maven Wrapper.

## Alternativas consideradas

| Alternativa | Motivo da rejeição |
| --- | --- |
| Java puro + JDBC | Validação, serialização e documentação da API teriam de ser escritas à mão |
| Gradle | Equivalente em recursos; o `pom.xml` declarativo é mais direto de revisar |

## Consequências

- `./mvnw verify` exige só o JDK 25: o wrapper fixa a versão do Maven.
- Validação, OpenAPI, Actuator e testes de slice vêm integrados ao framework.
- Spring Boot 4 usa starters modulares e Jackson 3; material de Boot 2/3 nem sempre se aplica.
