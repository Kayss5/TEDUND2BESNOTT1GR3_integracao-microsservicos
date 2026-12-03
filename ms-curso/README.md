# ms-curso

Microsserviço de **Cursos** e **Disciplinas**.

- Porta: **8084**
- Banco: PostgreSQL próprio (`db_curso`)
- Registro: Eureka (`http://localhost:8761/eureka`)
- Segurança: JWT emitido pelo `ms-seguranca` (`tedund-ms-seguranca`), validado pela chave pública em `http://localhost:8082/.well-known/jwks.json`

O contrato REST (rotas, nomes dos campos JSON e formato dos erros) é **o mesmo do monolito**, para o front-end Angular continuar funcionando sem mudanças através do API gateway. A única diferença é o campo opcional `centroAcademicoNome` na requisição do curso (veja abaixo).

## Pré-requisitos

- Java 25
- PostgreSQL com o banco `db_curso` criado:
  ```sql
  CREATE DATABASE db_curso;
  ```
- Eureka Server (porta 8761) e ms-seguranca (porta 8082) rodando

## Configuração

Copie o `.env.example` para `.env` e preencha usuário e senha do banco:

```
DB_URL=jdbc:postgresql://localhost:5432/db_curso
DB_USERNAME=postgres
DB_PASSWORD=sua_senha
```

O `.env` é lido automaticamente pela aplicação e **não** vai para o git.

## Como rodar

```bash
./mvnw spring-boot:run        # Linux/Mac
mvnw.cmd spring-boot:run      # Windows
```

### Com Docker

```bash
docker build -t ms-curso .
docker run -p 8084:8084 --env-file .env \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/db_curso \
  -e EUREKA_URL=http://host.docker.internal:8761/eureka \
  -e JWK_SET_URI=http://host.docker.internal:8082/.well-known/jwks.json \
  ms-curso
```

> Dentro do container, `localhost` é o próprio container. Por isso, os outros serviços são acessados por `host.docker.internal`.

## Testes

```bash
./mvnw test
```

Os testes usam H2 em memória e não precisam de PostgreSQL, Eureka nem ms-seguranca.

## Permissões

Todas as rotas exigem token (`Authorization: Bearer <token>`).

| Ação | Cursos | Disciplinas |
|---|---|---|
| Ler (GET) | qualquer usuário logado | qualquer usuário logado |
| Criar, editar, inativar | ADMINISTRADOR | ADMINISTRADOR ou COLABORADOR |

## Endpoints

Não existe exclusão física: os registros só são **inativados** (`status` = `INATIVO`).
Todo registro novo começa com `status` = `ATIVO` e recebe `dataCadastramento` automaticamente.

### Cursos — `/api/cursos`

| Método | Rota | Resposta |
|---|---|---|
| GET | `/api/cursos` | 200 — lista (filtro opcional `?status=ATIVO` ou `?status=INATIVO`) |
| GET | `/api/cursos/{id}` | 200 — curso |
| GET | `/api/cursos/{id}/disciplinas` | 200 — lista de disciplinas do curso (formato de Disciplina) |
| POST | `/api/cursos` | 201 — criado, com header `Location` |
| PUT | `/api/cursos/{id}` | 200 — atualizado |
| PATCH | `/api/cursos/{id}/inativar` | 200 — curso inativado (com corpo) |

Requisição (POST/PUT):

```json
{
  "sigla": "ADS",
  "descricao": "Analise e Desenvolvimento de Sistemas",
  "turnos": ["MATUTINO", "NOTURNO"],
  "coordenador": "Maria",
  "centroAcademicoId": 1,
  "centroAcademicoNome": "Centro Academico Inicial"
}
```

| Campo | Regra |
|---|---|
| `sigla` | obrigatório, até 255 caracteres |
| `descricao` | obrigatório, até 255 caracteres |
| `turnos` | lista não vazia de `MATUTINO`, `VESPERTINO`, `NOTURNO` (repetições são removidas e a lista é ordenada nessa ordem) |
| `coordenador` | obrigatório |
| `centroAcademicoId` | obrigatório |
| `centroAcademicoNome` | opcional — **preenchido pelo API gateway** |

#### Centro Acadêmico (vínculo com o ms-instituicao)

O Centro Acadêmico mora no **ms-instituicao**. Pela regra do grupo, os microsserviços **não chamam uns aos outros** e não há chave estrangeira entre bancos de serviços diferentes. Por isso o curso guarda apenas:

- `centroAcademicoId` — o id do CA (obrigatório, sem FK);
- `centroAcademicoNome` — uma cópia do nome do CA.

Quem valida se o CA existe e **preenche `centroAcademicoNome`** na requisição é o **API gateway**, antes de encaminhar o POST/PUT para este serviço. O ms-curso apenas salva o que chegar (se o nome não vier, fica `null`).

Resposta:

```json
{
  "id": 1,
  "sigla": "ADS",
  "descricao": "Analise e Desenvolvimento de Sistemas",
  "turnos": ["MATUTINO", "NOTURNO"],
  "coordenador": "Maria",
  "centroAcademicoId": 1,
  "centroAcademicoNome": "Centro Academico Inicial",
  "status": "ATIVO",
  "dataCadastramento": "2026-12-03T10:15:30.123"
}
```

No banco, os turnos ficam em uma coluna de texto (`"MATUTINO,NOTURNO"`), como no monolito; valores desconhecidos são ignorados na leitura.

### Disciplinas — `/api/disciplinas`

| Método | Rota | Resposta |
|---|---|---|
| GET | `/api/disciplinas` | 200 — lista (filtro opcional `?status=ATIVO` ou `?status=INATIVO`) |
| GET | `/api/disciplinas/{id}` | 200 — disciplina |
| POST | `/api/disciplinas` | 201 — criada, com header `Location` |
| PUT | `/api/disciplinas/{id}` | 200 — atualizada |
| PATCH | `/api/disciplinas/{id}/inativar` | 200 — disciplina inativada (com corpo) |

Requisição (POST/PUT):

```json
{ "sigla": "JAVA1", "descricao": "Programacao Java", "cargaHoraria": 80, "cursoId": 1 }
```

| Campo | Regra |
|---|---|
| `sigla` | obrigatório, até 255 caracteres |
| `descricao` | obrigatório, até 255 caracteres |
| `cargaHoraria` | obrigatório, maior que zero |
| `cursoId` | obrigatório; o curso precisa existir (senão 404) |

Resposta:

```json
{
  "id": 1,
  "sigla": "JAVA1",
  "descricao": "Programacao Java",
  "cargaHoraria": 80,
  "cursoId": 1,
  "cursoSigla": "ADS",
  "status": "ATIVO",
  "dataCadastramento": "2026-12-03T10:15:30.123"
}
```

Inativar um curso **não** inativa nem apaga as disciplinas dele, porque elas podem estar em uso nos interesses e na grade de horários de outros serviços.

## Erros

Todos os erros seguem o formato **ProblemDetail**, igual ao `GlobalExceptionHandler` do monolito (`title`, `detail` e, nos erros de validação, o mapa `erros` campo → mensagem):

| Status | `title` | Quando |
|---|---|---|
| 400 | Erro de validação | Dados inválidos (campos em `erros`), JSON malformado/turno inválido ou `?status=` inválido |
| 401 | — | Sem token ou token inválido |
| 403 | — | Usuário sem o perfil exigido |
| 404 | Recurso não encontrado | Curso ou Disciplina não encontrado |
| 409 | Regra de negócio violada | Regra de negócio violada |

```json
{ "type": "about:blank", "title": "Erro de validação", "status": 400, "detail": "Dados inválidos",
  "instance": "/api/cursos", "erros": { "turnos": "Os turnos oferecidos são obrigatórios" } }
```

```json
{ "type": "about:blank", "title": "Recurso não encontrado", "status": 404,
  "detail": "Curso não encontrado: 999", "instance": "/api/cursos/999" }
```

## Estrutura

```
controller/          CursoController, DisciplinaController
dto/                 CursoRequest/CursoResponse, DisciplinaRequest/DisciplinaResponse
model/entity/        EntidadeBase (id, dataCadastramento, status), Curso, Disciplina, Status, Turno
model/repository/    CursoRepository, DisciplinaRepository
model/service/       CursoService, DisciplinaService
config/              SecurityConfig, JwtConfig
exception/           GlobalExceptionHandler, RecursoNaoEncontradoException (404), RegraNegocioException (409)
```
