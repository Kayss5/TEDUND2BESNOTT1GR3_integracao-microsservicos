# ms-curso

Microsserviço de **Cursos** e **Disciplinas**.

- Porta: **8084**
- Banco: PostgreSQL próprio (`db_curso`)
- Registro: Eureka (`http://localhost:8761/eureka`)
- Segurança: JWT emitido pelo `ms-seguranca` (`tedund-ms-seguranca`), validado pela chave pública em `http://localhost:8082/.well-known/jwks.json`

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

### Cursos — `/api/cursos`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/cursos` | Lista todos |
| GET | `/api/cursos/{id}` | Busca por id |
| GET | `/api/cursos/{id}/disciplinas` | Lista as disciplinas do curso |
| POST | `/api/cursos` | Cria |
| PUT | `/api/cursos/{id}` | Atualiza |
| PATCH | `/api/cursos/{id}/inativar` | Inativa (não apaga) |

```json
{ "nome": "ADS", "descricao": "Analise e Desenvolvimento de Sistemas", "cargaHoraria": 2400 }
```

### Disciplinas — `/api/disciplinas`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/disciplinas` | Lista todas |
| GET | `/api/disciplinas/{id}` | Busca por id |
| POST | `/api/disciplinas` | Cria |
| PUT | `/api/disciplinas/{id}` | Atualiza |
| PATCH | `/api/disciplinas/{id}/inativar` | Inativa (não apaga) |

```json
{ "nome": "Programacao Java", "cargaHoraria": 80, "cursoId": 1 }
```

Resposta:

```json
{ "id": 1, "nome": "Programacao Java", "cargaHoraria": 80, "cursoId": 1, "cursoNome": "ADS", "status": "ATIVO" }
```

Inativar um curso **não** inativa nem apaga as disciplinas dele, porque elas podem estar em uso nos interesses e na grade de horários de outros serviços.

## Erros

Todos os erros seguem o formato **ProblemDetail**:

| Status | Quando |
|---|---|
| 400 | Dados inválidos (lista dos campos em `campos`) |
| 401 | Sem token ou token inválido |
| 403 | Usuário sem o perfil exigido |
| 404 | Curso ou Disciplina não encontrado |

```json
{ "type": "about:blank", "title": "Not Found", "status": 404, "detail": "Curso nao encontrado: 999", "instance": "/api/cursos/999" }
```

## Estrutura

```
controller/          CursoController, DisciplinaController
dto/                 CursoDTO, DisciplinaDTO
model/entity/        EntidadeBase (id + status), Curso, Disciplina, Status
model/repository/    CursoRepository, DisciplinaRepository
model/service/       CursoService, DisciplinaService
config/              SecurityConfig, JwtConfig
exception/           GlobalExceptionHandler
```
