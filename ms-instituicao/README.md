# ms-instituicao

Microsserviço de **IES (Instituição de Ensino Superior)** e **Centros Acadêmicos**.

- Porta: **8083**
- Banco: PostgreSQL próprio (`db_instituicao`)
- Registro: Eureka (`http://localhost:8761/eureka`)
- Segurança: JWT emitido pelo `ms-seguranca` (`tedund-ms-seguranca`), validado pela chave pública em `http://localhost:8082/.well-known/jwks.json`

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

### IES — `/api/ies`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/ies` | Lista todas |
| GET | `/api/ies/{id}` | Busca por id |
| GET | `/api/ies/{id}/centros-academicos` | Lista os CAs da IES |
| POST | `/api/ies` | Cria |
| PUT | `/api/ies/{id}` | Atualiza |
| PATCH | `/api/ies/{id}/inativar` | Inativa (não apaga) |

```json
{ "nome": "Universidade Catolica do Salvador", "sigla": "UCSAL", "cnpj": "00.000.000/0001-00", "endereco": "Salvador - BA" }
```

### Centros Acadêmicos — `/api/centros-academicos`

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/centros-academicos` | Lista todos |
| GET | `/api/centros-academicos/{id}` | Busca por id |
| POST | `/api/centros-academicos` | Cria |
| PUT | `/api/centros-academicos/{id}` | Atualiza |
| PATCH | `/api/centros-academicos/{id}/inativar` | Inativa (não apaga) |

```json
{ "nome": "CA Computacao", "coordenador": "Joao", "iesId": 1 }
```

Resposta:

```json
{ "id": 2, "nome": "CA Computacao", "coordenador": "Joao", "iesId": 1, "iesNome": "Universidade Catolica do Salvador", "status": "ATIVO" }
```

## Erros

Todos os erros seguem o formato **ProblemDetail**:

| Status | Quando |
|---|---|
| 400 | Dados inválidos (lista dos campos em `campos`) |
| 401 | Sem token ou token inválido |
| 403 | Usuário sem perfil ADMINISTRADOR |
| 404 | IES ou Centro Acadêmico não encontrado |

```json
{ "type": "about:blank", "title": "Not Found", "status": 404, "detail": "Centro Academico nao encontrado: 999", "instance": "/api/centros-academicos/999" }
```

## Estrutura

```
controller/          IesController, CentroAcademicoController
dto/                 IesDTO, CentroAcademicoDTO
model/entity/        EntidadeBase (id + status), Ies, CentroAcademico, Status
model/repository/    IesRepository, CentroAcademicoRepository
model/service/       IesService, CentroAcademicoService
config/              SecurityConfig, JwtConfig, DadosIniciais
exception/           GlobalExceptionHandler
```
