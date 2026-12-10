# 0003. Organizar em camadas simples, agrupadas por funcionalidade

## Status

Aceita em 2026-12-10.

## Contexto

O sistema é um CRUD com regras de negócio reais: capacidade do curso, matrícula ativa única, notas só em matrícula ativa e cálculo da situação acadêmica.

## Decisão

pacotes `student`, `course` e `enrollment`, cada um com controller, service e repository, mais um pacote `shared`.

## Alternativas consideradas

| Alternativa | Motivo da rejeição |
| --- | --- |
| Pacotes por tipo (`controller/`, `service/`) | Uma mudança numa funcionalidade se espalha por vários pacotes |
| Hexagonal (portas e adaptadores) | Interfaces e mapeamentos extras sem ganho real neste tamanho de domínio |

## Consequências

- Cada funcionalidade fica num lugar só; DTOs são `record`s e entidades não saem do service.
- As invariantes ficam nas entidades (ex.: `Enrollment.addGrade`) e o cálculo da situação é uma função pura, testável sem Spring.
- Entidades JPA servem de modelo de domínio e são mutáveis, mas só por métodos com intenção (`cancel()`, `updateDetails()`).
- Se o domínio crescer muito, a separação hexagonal volta a ser avaliada em nova ADR.
