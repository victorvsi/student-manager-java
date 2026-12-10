# 0002. Usar PostgreSQL com Flyway e testar contra banco real

## Status

Aceita em 2026-12-10.

## Contexto

Regras do domínio dependem de restrições do banco: e-mail e código de curso únicos, e no máximo uma matrícula **ativa** por aluno e curso (índice único parcial). O esquema precisa evoluir com histórico, e os testes precisam reproduzir o banco de produção.

## Decisão

PostgreSQL 18 com migrações Flyway, Hibernate só validando o esquema e testes de integração em PostgreSQL real via Testcontainers.

## Alternativas consideradas

| Alternativa | Motivo da rejeição |
| --- | --- |
| H2 nos testes | Outro dialeto: índices parciais e tipos se comportam diferente do PostgreSQL |
| `ddl-auto=update` | Mudanças de esquema sem histórico nem revisão |

## Consequências

- O mesmo banco em desenvolvimento, teste e produção; o índice parcial é testado de verdade.
- `./mvnw spring-boot:test-run` sobe a API com um banco descartável, sem configurar credenciais.
- Os testes de integração exigem Docker e são mais lentos.
- Toda mudança de tabela é uma nova migração `V<n>__descricao.sql`.
