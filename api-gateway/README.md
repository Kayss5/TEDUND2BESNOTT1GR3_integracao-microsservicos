# API Gateway — TED 2ª Unidade

Ponto único de entrada do front-end Angular e orquestrador das chamadas aos microsserviços. Porta `8080`; registra-se no Eureka como `api-gateway`; não possui banco de dados.

## Rotas repassadas (sem orquestração)

| Caminho recebido | Serviço Eureka |
|---|---|
| `/api/auth/**` | `ms-seguranca` |
| `/api/docentes/**` | `ms-docente` |
| `/api/ies/**`, `/api/centros-academicos/**` | `ms-instituicao` |
| `/api/cursos/**`, `/api/disciplinas/**` | `ms-curso` |
| `/api/horarios-colaborador/**` | `ms-grade-horarios` |
| `/api/horarios-usuario/**`, `/api/interesses-disciplinas/**` | `ms-disponibilidade` |
| `/api/relatorios/emitidos/**` | `ms-relatorios` (histórico) |
| `/api/auditoria/**` | `ms-auditoria` (reescreve para `/auditorias/**`) |

Os serviços devem anunciar exatamente os nomes indicados em `spring.application.name`. Os endpoints dos serviços, exceto auditoria, devem manter os caminhos `/api/...` definidos pelo contrato da primeira unidade. As rotas `/internal/**` dos serviços não são expostas.

## Orquestração (feita pelo próprio gateway)

Controllers do gateway têm prioridade sobre as rotas acima. O gateway chama os serviços pelo nome no Eureka (`http://ms-...`), repassando o token do usuário; os microsserviços não chamam uns aos outros.

### Mapa Final (`/api/mapa-final/**`)
O front envia só `{ "diaHorarioUsuarioId", "disciplinaId" }`.

- `POST /api/mapa-final` e `PUT /api/mapa-final/{id}`:
  1. busca a disponibilidade em `ms-disponibilidade` (`404` se não existir; `409` "A disponibilidade escolhida está inativa");
  2. busca o docente da disponibilidade em `ms-docente` (`GET /api/docentes/lote`; `409` "O docente está inativo");
  3. busca a disciplina em `ms-curso` (`404` se não existir; `409` "A disciplina está inativa");
  4. chama o `ms-mapa-final` com o corpo completo (ids + dados de exibição) e devolve a resposta dele.
- `PATCH /api/mapa-final/{id}/ativar`: busca o registro no `ms-mapa-final`, repete as validações 1 a 3 e então chama `PATCH .../ativar`.
- `GET /api/mapa-final`, `GET /api/mapa-final/{id}` e `PATCH /api/mapa-final/{id}/inativar`: repasse direto (feito pelo mesmo controller, para evitar `405` em caminhos parcialmente mapeados).

### Relatórios (`GET /api/relatorios/...`)
Para cada `GET` do front, o gateway busca os dados nos serviços donos e faz `POST` no mesmo caminho do `ms-relatorios`, com `emitidoPor` (usuário do token):

| GET do front | Dados buscados |
|---|---|
| `/administrador/estrutura` | IES e Centros Acadêmicos (`ms-instituicao`), cursos (`ms-curso`) |
| `/administrador/docentes` | docentes (`ms-docente`), Centros Acadêmicos (`ms-instituicao`) |
| `/colaborador/dias-horarios?semestre=&status=` | horários (`ms-grade-horarios`), docentes |
| `/colaborador/mapa-disponibilidade?semestre=` | disponibilidades e interesses (`ms-disponibilidade`), docentes, disciplinas (`ms-curso`) |
| `/usuario?semestre=` | o docente logado (claim `id`), as disponibilidades e interesses dele, disciplinas |

Se um serviço necessário estiver fora do ar, a resposta é `503` com `ProblemDetail`.

## Segurança

- O token é um JWT **RS256** emitido pelo `ms-seguranca` (emissor `tedund-ms-seguranca`, claim `perfis`). O gateway valida pela chave pública publicada em `${SEGURANCA_URL}/.well-known/jwks.json` (padrão `http://localhost:8082`); não há segredo compartilhado.
- `POST /api/auth/login` é público; as demais rotas exigem token; `/api/auditoria/**` exige o perfil `ADMINISTRADOR`.
- CORS: o gateway libera as origens de `FRONTEND_ORIGINS` (padrão `http://localhost:4200`) e remove cabeçalhos CORS duplicados vindos dos serviços.
- As rotas de serviços sem segurança própria (`ms-mapa-final`, `ms-relatorios`, `ms-grade-horarios`, `ms-disponibilidade`, `ms-curso`, `ms-instituicao`) aceitam qualquer usuário autenticado; a restrição por perfil dessas rotas ainda não foi definida aqui.

## Auditoria

Um `WebFilter` registra no `ms-auditoria` as operações `POST`, `PUT`, `PATCH` e `DELETE` de usuários autenticados (exceto `/api/auth/**` e a própria auditoria), inclusive as orquestradas pelo gateway. Se a auditoria estiver indisponível, a resposta da operação principal não é afetada.

## Execução

Inicie primeiro o Eureka e depois os microsserviços e o Gateway. Variáveis opcionais: `EUREKA_URL`, `SEGURANCA_URL`, `FRONTEND_ORIGINS`.

```powershell
./mvnw.cmd spring-boot:run
```

Front-end: `http://localhost:8080/api` (sem alteração de URL base).

Consulte `TESTES-MANUAIS.md` para a ordem de inicialização e os testes integrados.
