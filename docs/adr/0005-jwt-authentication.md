# 0005. Autenticar com JWT emitido pela própria API

## Status

Aceita em 2026-12-10.

## Contexto

A API expõe dados pessoais (e-mail, data de nascimento) e operações que alteram notas. Cada operação precisa de um usuário identificado e de uma permissão compatível com o papel dele.

| Perfil | Pode |
| --- | --- |
| `SECRETARY` | Alunos, cursos, matrículas (criar, cancelar, concluir) e usuários |
| `TEACHER` | Lançar, corrigir e remover notas |
| Ambos | Consultar qualquer recurso |

## Decisão

`POST /api/auth/login` troca usuário e senha (BCrypt, no PostgreSQL) por um JWT HS256; os perfis `SECRETARY` e `TEACHER` controlam o acesso.

## Alternativas consideradas

| Alternativa | Motivo da rejeição |
| --- | --- |
| HTTP Basic | Credenciais em toda requisição e sem expiração |
| Servidor de identidade externo (Keycloak) | Um serviço e uma configuração de realm a mais para dois perfis |

## Consequências

- API stateless; o Resource Server do Spring Security valida assinatura e expiração do token.
- Sem biblioteca de JWT extra: emissão com o `NimbusJwtEncoder` que já vem com o Spring Security.
- Não há revogação de token antes de expirar; a validade é curta (padrão de 1 hora).
- O segredo de assinatura (`JWT_SECRET`, mínimo de 32 bytes) é obrigatório na inicialização.
- O primeiro usuário `SECRETARY` é criado a partir de `BOOTSTRAP_USERNAME` e `BOOTSTRAP_PASSWORD` quando não há nenhum usuário.
