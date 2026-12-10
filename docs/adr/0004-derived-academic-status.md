# 0004. Calcular a situação acadêmica em vez de gravá-la

## Status

Aceita em 2026-12-10.

## Contexto

A situação acadêmica depende do estado da matrícula e da média das notas. Gravada numa coluna, ela teria de ser recalculada a cada alteração de nota e poderia divergir delas.

| Matrícula | Média ponderada | Situação |
| --- | --- | --- |
| `ACTIVE` | qualquer (parcial exibida) | `IN_PROGRESS` |
| `CANCELLED` | qualquer | `CANCELLED` |
| `COMPLETED` | ≥ 7,00 | `APPROVED` |
| `COMPLETED` | ≥ 5,00 e < 7,00 | `RECOVERY` |
| `COMPLETED` | < 5,00 | `FAILED` |

Média = Σ(nota × peso) / Σ(peso), arredondada para 2 casas (`HALF_UP`). Concluir uma matrícula exige ao menos uma nota.

## Decisão

a situação é derivada do estado da matrícula e da média ponderada por `AcademicStatusCalculator`, uma função pura.

## Alternativas consideradas

| Alternativa | Motivo da rejeição |
| --- | --- |
| Coluna `academic_status` atualizada pelo service | Estado duplicado, com risco de inconsistência |

## Consequências

- Uma única fonte de verdade (as notas) e os limiares como constantes num só lugar.
- Filtrar por situação no banco (ex.: "listar reprovados") exigirá agregação no SQL ou visão materializada, decidida em nova ADR.
