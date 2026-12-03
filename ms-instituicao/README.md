# ms-instituicao

Microsserviço de **IES (Instituição de Ensino Superior)** e **Centros Acadêmicos**.

- Porta: **8083**
- Banco: PostgreSQL próprio (`db_instituicao`)
- Registro: Eureka (`http://localhost:8761/eureka`)
- Segurança: JWT emitido pelo `ms-seguranca` (`tedund-ms-seguranca`), validado pela chave pública em `http://localhost:8082/.well-known/jwks.json`

O contrato REST (rotas, nomes dos campos JSON e formato dos erros) é **o mesmo do monolito**, para o front-end Angular continuar funcionando sem mudanças através do API gateway.

## Pré-requisitos

- Java 25
- PostgreSQL com o banco `db_instituicao` criado:
  ```sql
  CREATE DATABASE db_instituicao;
  ```
- Eureka Server (porta 8761) e ms-seguranca (porta 8082) rodando

## Configuração

Copie o `.env.example` para `.env` e preencha usuário e senha do banco:

```
DB_URL=jdbc:postgresql://localhost:5432/db_instituicao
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
docker build -t ms-instituicao .
docker run -p 8083:8083 --env-file .env \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/db_instituicao \
  -e EUREKA_URL=http://host.docker.internal:8761/eureka \
  -e JWK_SET_URI=http://host.docker.internal:8082/.well-known/jwks.json \
  ms-instituicao
```

> Dentro do container, `localhost` é o próprio container. Por isso, os outros serviços são acessados por `host.docker.internal`.

## Testes

```bash
./mvnw test
```

Os testes usam H2 em memória e não precisam de PostgreSQL, Eureka nem ms-seguranca.

## Dados iniciais

Na primeira subida (banco vazio), o serviço cria:

| Tipo | id | Dados |
|---|---|---|
| IES | 1 | Universidade Catolica do Salvador (UCSAL) |
| Centro Acadêmico | 1 | Centro Academico Inicial, da UCSAL |

O admin do ms-docente usa `ADMIN_CENTRO_ACADEMICO_ID=1`.

## Endpoints

Todas as rotas exigem token com perfil **ADMINISTRADOR**
(`Authorization: Bearer <token>`).

Não existe exclusão física: os registros só são **inativados** (`status` = `INATIVO`).
Todo registro novo começa com `status` = `ATIVO` e recebe a data de cadastro automaticamente.

### IES — `/api/ies`

| Método | Rota | Resposta |
|---|---|---|
| GET | `/api/ies` | 200 — lista de IES |
| GET | `/api/ies/{id}` | 200 — IES |
| GET | `/api/ies/{id}/centros-academicos` | 200 — lista de Centros Acadêmicos da IES (formato abaixo) |
| POST | `/api/ies` | 201 — IES criada |
| PUT | `/api/ies/{id}` | 200 — IES atualizada |
| PATCH | `/api/ies/{id}/inativar` | 204 — sem corpo |
| PATCH | `/api/ies/{id}/ativar` | 204 — sem corpo |

Requisição (POST/PUT):

```json
{
  "sigla": "UCSAL",
  "nome": "Universidade Catolica do Salvador",
  "emailCentral": "contato@ucsal.br",
  "telefoneCentral": "71 3203-8800",
  "nomeReitor": "Fulano de Tal",
  "proReitorias": "Pró-Reitoria de Graduação\nPró-Reitoria de Pesquisa"
}
```

| Campo | Regra |
|---|---|
| `sigla` | obrigatório; salvo sem espaços nas pontas e em maiúsculas; **não pode repetir** (409) |
| `nome` | obrigatório |
| `emailCentral` | obrigatório, e-mail válido |
| `telefoneCentral` | obrigatório |
| `nomeReitor` | obrigatório |
| `proReitorias` | opcional, texto livre (uma por linha), até 1000 caracteres |

Resposta:

```json
{
  "id": 1,
  "sigla": "UCSAL",
  "nome": "Universidade Catolica do Salvador",
  "emailCentral": "contato@ucsal.br",
  "telefoneCentral": "71 3203-8800",
  "nomeReitor": "Fulano de Tal",
  "proReitorias": "Pró-Reitoria de Graduação\nPró-Reitoria de Pesquisa",
  "status": "ATIVO",
  "dataCadastro": "2026-12-03T10:15:30.123"
}
```

> Na IES o campo de data se chama `dataCadastro` (igual ao `IesResponse` do monolito). Nas outras entidades é `dataCadastramento`.

### Centros Acadêmicos — `/api/centros-academicos`

| Método | Rota | Resposta |
|---|---|---|
| GET | `/api/centros-academicos` | 200 — lista (filtro opcional `?status=ATIVO` ou `?status=INATIVO`) |
| GET | `/api/centros-academicos/{id}` | 200 — Centro Acadêmico |
| POST | `/api/centros-academicos` | 201 — criado, com header `Location` |
| PUT | `/api/centros-academicos/{id}` | 200 — atualizado |
| PATCH | `/api/centros-academicos/{id}/inativar` | 200 — Centro Acadêmico inativado (com corpo) |

Requisição (POST/PUT):

```json
{
  "nome": "CA Computacao",
  "emailCentral": "ca@ucsal.br",
  "telefoneCentral": "71 9999-0000",
  "coordenador": "Joao",
  "iesId": 1
}
```

| Campo | Regra |
|---|---|
| `nome` | obrigatório, até 255 caracteres |
| `emailCentral` | opcional, e-mail válido |
| `telefoneCentral` | opcional |
| `coordenador` | obrigatório (um único coordenador por CA) |
| `iesId` | obrigatório; a IES precisa existir (senão 404) |

Resposta:

```json
{
  "id": 2,
  "nome": "CA Computacao",
  "emailCentral": "ca@ucsal.br",
  "telefoneCentral": "71 9999-0000",
  "coordenador": "Joao",
  "iesId": 1,
  "iesNome": "Universidade Catolica do Salvador",
  "status": "ATIVO",
  "dataCadastramento": "2026-12-03T10:15:30.123"
}
```

> O `ms-curso` guarda só o `id` e uma cópia do `nome` do Centro Acadêmico (campos `centroAcademicoId` / `centroAcademicoNome` do curso). Quem consulta este serviço para validar o CA e preencher o nome é o **API gateway**; os microsserviços não chamam uns aos outros.

## Erros

Todos os erros seguem o formato **ProblemDetail**, igual ao `GlobalExceptionHandler` do monolito (`title`, `detail` e, nos erros de validação, o mapa `erros` campo → mensagem):

| Status | `title` | Quando |
|---|---|---|
| 400 | Erro de validação | Dados inválidos (campos em `erros`), JSON malformado ou `?status=` inválido |
| 401 | — | Sem token ou token inválido |
| 403 | — | Usuário sem perfil ADMINISTRADOR |
| 404 | Recurso não encontrado | IES ou Centro Acadêmico não encontrado |
| 409 | Regra de negócio violada | Sigla de IES já cadastrada |

```json
{ "type": "about:blank", "title": "Erro de validação", "status": 400, "detail": "Dados inválidos",
  "instance": "/api/ies", "erros": { "nome": "O nome não pode estar em branco" } }
```

```json
{ "type": "about:blank", "title": "Regra de negócio violada", "status": 409,
  "detail": "Já existe uma IES cadastrada com a sigla UCSAL", "instance": "/api/ies" }
```

## Estrutura

```
controller/          IesController, CentroAcademicoController
dto/                 IesRequest/IesResponse, CentroAcademicoRequest/CentroAcademicoResponse
model/entity/        EntidadeBase (id, dataCadastramento, status), Ies, CentroAcademico, Status
model/repository/    IesRepository, CentroAcademicoRepository
model/service/       IesService, CentroAcademicoService
config/              SecurityConfig, JwtConfig, DadosIniciais
exception/           GlobalExceptionHandler, RecursoNaoEncontradoException (404), RegraNegocioException (409)
```
