# Contas de teste (ambiente local)

Contas do banco de desenvolvimento local (container `treinamais-postgres`).
**Apenas para testes locais. Não use essas senhas em produção.**

Senha de todas as contas: **`123456`** (login conferido em 30/11/2026 via `POST /api/auth/login`).

| E-mail | Nome | Tipo | usuarios.id | Perfil | Vínculo |
|---|---|---|---|---|---|
| `teste@mail.com` | Fulano Teste | ALUNO | 1 | alunos.id = 1 | professor: Ze Prof (professores.id = 1) |
| `zprof@mail.com` | Ze Prof | PROFESSOR | 4 | professores.id = 1 | professor do Fulano Teste |
| `cprof@mail.com` | Ciclano Prof | PROFESSOR | 2 | professores.id = 2 | sem alunos |
| `bprof@mail.com` | Beltrano Prof | PROFESSOR | 3 | professores.id = 3 | sem alunos |

Observações:
- `usuarios.id` ≠ `professores.id`/`alunos.id`: a API usa os ids de perfil
  (ex.: `GET /api/progresso/alunos/{alunoId}` usa `alunos.id`).
- Fulano Teste já tem 1 registro de progresso (30/11/2026, sem fotos).
- Para ver o progresso de um aluno como professor, use `zprof@mail.com` (é o único vinculado).

## Trocar de conta no app

Painel → menu ⋮ → **Sair** → entrar com outra conta na tela de login.
A sessão fica salva no aparelho: ao reabrir o app, ele volta direto para o painel da última conta.

## Conferir as contas / senhas

```sh
# Listar usuários do banco local
docker exec treinamais-postgres psql -U treinamais -d treinamais \
  -c "SELECT id, nome, email, tipo, status FROM usuarios ORDER BY id;"

# Testar um login (200 = senha correta, 401 = incorreta)
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  --data '{"email":"zprof@mail.com","senha":"123456"}'
```

Ao criar novas contas de teste, adicione-as nesta tabela.
