# Plano de construção: `ms-seguranca` (8082) e `ms-docente` (8089)

> Origem: monólito `TEDUND1BESNOTT1GR3_BACK` (Java 25, Spring Boot 4.1.1, PostgreSQL 18, JWT via OAuth2 Resource Server, BCrypt).
> Responsável: André. Escopo definido pela equipe: **login, senha (BCrypt) e JWT** + **cadastro de docentes**.

---

## Decisões da equipe (25/11/2026)

| Assunto | Decisão | Situação |
| --- | --- | --- |
| Token JWT (RS256 + JWKS, claims `id`, `matricula`, `nome`, `perfis`) | Aceito: os colegas copiam o `JwtConfig.java` do ms-docente | Fechado |
| Docente logado nos outros ms | Ler o claim `id` do token em vez de buscar por e-mail | Explicado aos colegas |
| Nome/status de docentes nos outros ms | Chamar `GET /api/docentes/lote?ids=...` (e `/api/docentes` quando precisar de todos) | Fechado |
| Centro Acadêmico | Um colega está construindo; André repassa porta, rota e id do CA inicial | Aguardando |
| API Gateway, Service Discovery e ms-auditoria | Responsável: Alanna | Depois (afeta o ms-seguranca e o ms-docente: registrar no discovery e enviar auditoria) |
| Chave interna (`INTERNAL_KEY`) | A definir | Depois |
| Repositório | Um repositório por serviço | Fechado |
| Portas | ms-seguranca **8082**, ms-docente **8089** | Aplicado |
| Versões (Java 25 / Boot 4.1.3, igual ao discovery), `ProblemDetail` e 503 | Aceito | Fechado |
| Contorno do Windows (pasta de usuário com acento) | Aceito | Fechado |
| Relatório administrativo de docentes | Ainda não decidido | Aberto |
| Estrutura do compose (único ou por serviço) | Ainda não decidido | Aberto |

---

## 0. Foco atual: o que construímos sem depender da equipe

> **Status (22/11/2026):** tudo marcado como "Construir já" foi implementado nas pastas `ms-seguranca/` e `ms-docente/`. São 26 testes automatizados passando, e o fluxo completo foi validado com os dois serviços rodando (login do admin → cadastro → login do docente → troca de senha → edição → inativação → login recusado). O mesmo fluxo também passou no `docker compose` (PostgreSQL 18, um banco por serviço). Depois de reiniciar os serviços, os tokens já emitidos continuaram válidos e o administrador não foi duplicado. Ainda não testada: a integração com o front.

Tudo que só envolve os **meus dois serviços** é construído agora. Onde existe dependência externa, o código fica com um **ponto de extensão desligado por padrão**, que é só configurar quando a equipe decidir.

| Item | Situação | Como fica sem o alinhamento |
| --- | --- | --- |
| ms-seguranca completo (login, BCrypt, JWT, `/auth/me`, troca de senha, JWKS) | **Construir já** | RS256 + JWKS; chave RSA salva em arquivo para sobreviver a reinícios |
| API interna de credenciais (`/internal/credenciais`) | **Construir já** | Protegida por `X-Internal-Key` |
| ms-docente: cadastro, edição, inativação, listagem | **Construir já** | Mesmo JSON do monólito |
| Sincronização ms-docente → ms-seguranca + compensação | **Construir já** | São os meus dois serviços |
| Endpoints para os colegas (`/api/docentes/lote`, `/internal/docentes/{id}/resumo`) | **Construir já** | Contrato proposto; colegas usam quando quiserem |
| Administrador inicial | **Construir já** | ms-docente cria o docente admin e a credencial (idempotente) |
| Validação do Centro Acadêmico | Ponto de extensão | `ESTRUTURA_URL` vazio → aceita o `centroAcademicoId` sem validar; preenchido → consulta `GET /api/centros-academicos/{id}` |
| CORS | **Construir já** | Em cada serviço, configurável por `FRONTEND_ORIGINS` (permite testar o front sem gateway) |
| Filtro de origem (RNF005) | Pendente | Vai para o gateway; no ms ele bloquearia as chamadas entre serviços |
| API Gateway (8080) | Pendente (equipe) | Front pode chamar 8082/8089 direto em desenvolvimento |
| Auditoria (RF007) | Pendente (equipe) | Não implementada nos meus serviços até definirem o dono |
| Uso do claim `id` pelos outros ms | Pendente (equipe) | O token já leva `id`, `matricula`, `nome` e `perfis` |
| Testes e `compose.yaml` dos meus serviços | **Construir já** | Testes com H2 em memória; compose com Postgres + 2 serviços |

---

## 1. O que sai do monólito para cada serviço

| Classe no monólito | Vai para | Observação |
| --- | --- | --- |
| `security/TokenService` | ms-seguranca | Passa a ser o **único emissor** de tokens |
| `security/JwtConfig` | ms-seguranca (encoder) + **todos** os ms (decoder) | Ver decisão D2 |
| `security/SecurityConfig` (`PasswordEncoder` BCrypt) | ms-seguranca | Regras de rota de docentes vão para o ms-docente |
| `security/DocenteUserDetailsService` | **descartar** | O login já é feito manualmente no `AuthService` |
| `security/OrigemFrontEndFilter` + CORS | API Gateway (ou cópia em cada ms) | Ver seção 8 |
| `service/AuthService`, `controller/AuthController` | ms-seguranca | `/api/auth/login` e `/api/auth/me` |
| `dto/LoginRequest`, `LoginResponse`, `UsuarioLogadoResponse` | ms-seguranca | **Manter o mesmo JSON** (o front Angular depende dele) |
| `entity/Docente` (sem `senha`), `EntidadeBase`, enums `Perfil`, `StatusCadastro` | ms-docente | `centroAcademico` vira `centroAcademicoId` (Long) |
| `service/DocenteService`, `controller/DocenteController`, `repository/DocenteRepository` | ms-docente | Regras RF005, RF006, RN005, RN009 continuam aqui |
| `dto/DocenteRequest`, `DocenteResponse`, `DocenteInativacaoRequest` | ms-docente | Manter o mesmo JSON |
| `config/AdministradorInicial` | dividido entre os dois | Ver seção 6.4 |
| `exception/*` (`GlobalExceptionHandler`, exceções) | copiar para os dois | Mesmo formato `ProblemDetail` |
| Testes `AuthServiceTest`, `AuthSegurancaWebTest`, `DocenteServiceTest` | ms-seguranca / ms-docente | Adaptar para os mocks dos clientes HTTP |

---

## 2. Decisões de arquitetura (recomendação)

**D1 – Quem é dono de quê (Database per Service)**

| Dado | Dono (fonte da verdade) | Réplica |
| --- | --- | --- |
| Matrícula, nome, e-mail, telefone, CA, perfis, status, motivo de inatividade | **ms-docente** | ms-seguranca guarda matrícula, e-mail, nome, perfis e ativo/inativo (só para emitir o token) |
| Hash BCrypt da senha | **ms-seguranca** | ninguém — a senha **nunca** é gravada no ms-docente |
| Token JWT | **ms-seguranca** | — |

Por que a réplica no ms-seguranca? Para o login não depender do ms-docente estar no ar e não fazer uma chamada HTTP a cada login. O ms-docente atualiza essa réplica sempre que cria/edita/inativa um docente.

**D2 – Assinatura do JWT: RS256 + JWKS (recomendado)**
- O ms-seguranca assina com **chave privada RSA** e publica a chave pública em `GET /.well-known/jwks.json`.
- Os demais ms (inclusive o ms-docente e os dos colegas) só **validam**, configurando uma linha:
  `spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://ms-seguranca:8082/.well-known/jwks.json`
- Vantagem: só o ms-seguranca consegue gerar token; ninguém mais precisa do segredo.
- Alternativa mais simples (se a equipe preferir): manter **HS256** com o mesmo `JWT_SECRET` em todos os serviços (é o que o monólito faz hoje). Funciona, mas qualquer serviço poderia forjar tokens.

**D3 – Claims do token (contrato para a equipe toda)**
```json
{
  "iss": "tedund-ms-seguranca",
  "sub": "email@ucsal.br",
  "id": 12,
  "matricula": "20231234",
  "nome": "Fulano de Tal",
  "perfis": ["COLABORADOR", "USUARIO"],
  "iat": ..., "exp": ...
}
```
No monólito os serviços faziam `docenteRepository.findByEmailIgnoreCase(principal.getName())`. Nos microsserviços **não há mais tabela de docente nos outros serviços**: eles devem ler o id do docente direto do token (`jwt.getClaim("id")`). Isso precisa ser combinado com a equipe (disponibilidade, interesses, grade, mapa final, relatórios).

**D4 – Comunicação entre serviços**: REST síncrono com `RestClient` + interfaces `@HttpExchange` (nativo do Spring Framework 7, não exige Spring Cloud). Endpoints internos ficam sob `/internal/**`, não são roteados pelo gateway e exigem o cabeçalho `X-Internal-Key` (segredo compartilhado via `.env`).

**D5 – Banco**: um PostgreSQL com dois bancos separados (`db_seguranca`, `db_docente`) ou um container por serviço. Nenhum serviço acessa o banco do outro.

---

## 3. Visão geral

```
                 Front Angular (localhost:4200)
                            │  /api/**
                            ▼
                 API Gateway (8080)  ← CORS / filtro de origem
        ┌───────────────────┼───────────────────────────────┐
        │ /api/auth/**      │ /api/docentes/**              │ /api/... (colegas)
        ▼                   ▼                               ▼
  ms-seguranca (8082)   ms-docente (8089)            ms-estrutura, ms-disponibilidade...
  db_seguranca          db_docente                   (validam o JWT via JWKS)
        ▲                   │
        └── /internal/credenciais (cria/atualiza/inativa) ──┘
                            │
                            └── GET /api/centros-academicos/{id} → serviço dono do CA
```

---

## 4. ms-seguranca (porta 8082)

### 4.1 Modelo de dados – tabela `credencial`
| Coluna | Tipo | Regra |
| --- | --- | --- |
| `docente_id` | BIGINT PK | id gerado pelo ms-docente |
| `matricula` | VARCHAR UNIQUE | login (RF001), busca case-insensitive |
| `email` | VARCHAR UNIQUE | vira o `sub` do token |
| `nome_completo` | VARCHAR | para `LoginResponse` e `/auth/me` |
| `senha_hash` | VARCHAR(60) | BCrypt |
| `ativo` | BOOLEAN | RF006: inativo não loga |
| `perfis` | tabela `credencial_perfil` | ADMINISTRADOR / COLABORADOR / USUARIO |
| `atualizado_em` | TIMESTAMP | |

### 4.2 Endpoints
| Método e rota | Acesso | Descrição |
| --- | --- | --- |
| `POST /api/auth/login` | público | `{matricula, senha}` → `{id, matricula, nomeCompleto, email, perfis, token}` (igual ao monólito) |
| `GET /api/auth/me` | autenticado | Dados do usuário a partir do token/credencial |
| `PATCH /api/auth/senha` | autenticado | (opcional) troca da própria senha `{senhaAtual, novaSenha}` |
| `GET /.well-known/jwks.json` | público (rede interna) | Chave pública para os outros ms |
| `POST /internal/credenciais` | `X-Internal-Key` | Cria credencial `{docenteId, matricula, email, nomeCompleto, senha, perfis}` — faz o BCrypt aqui |
| `PUT /internal/credenciais/{docenteId}` | `X-Internal-Key` | Atualiza dados replicados; senha opcional (só re-hash se vier) |
| `PATCH /internal/credenciais/{docenteId}/status` | `X-Internal-Key` | `{ativo: false}` na inativação |
| `DELETE /internal/credenciais/{docenteId}` | `X-Internal-Key` | Compensação se o cadastro do docente falhar |

### 4.3 Estrutura de pacotes
```
ms-seguranca/src/main/java/br/ucsal/tedund/seguranca/
├── controller/   AuthController, JwksController, CredencialInternaController
├── service/      AuthService, CredencialService, TokenService
├── entity/       Credencial, enums/Perfil
├── repository/   CredencialRepository
├── dto/          LoginRequest, LoginResponse, UsuarioLogadoResponse, CredencialRequest, StatusRequest
├── security/     SecurityConfig, JwtConfig (RSA), ChaveInternaFilter
├── config/       AdministradorInicial (credencial do admin)
└── exception/    GlobalExceptionHandler, CredenciaisInvalidasException, ...
```

### 4.4 Pontos de atenção
- Mensagem de erro genérica no login ("Matrícula ou senha inválida") – não revelar se a matrícula existe.
- `BCryptPasswordEncoder` (força padrão 10) só existe aqui.
- Chave RSA: gerar no startup para desenvolvimento; para entrega, ler de arquivo/variável (`JWT_PRIVATE_KEY`) para o token continuar válido após reiniciar.
- `/internal/**` e `/.well-known/**` **não** passam pelo gateway.

---

## 5. ms-docente (porta 8089)

### 5.1 Modelo de dados – tabela `docente`
Igual ao monólito, **sem** `senha` e com `centro_academico_id` como coluna simples (sem FK para outro banco):
`id, matricula (UNIQUE), nome_completo, email (UNIQUE), telefone, centro_academico_id, status, motivo_inatividade, data_cadastramento` + `docente_perfil (docente_id, perfil)`.

Opcional: guardar `centro_academico_nome` como cópia, para o `DocenteResponse` não precisar chamar outro serviço em toda listagem.

### 5.2 Endpoints
| Método e rota | Acesso | Descrição |
| --- | --- | --- |
| `GET /api/docentes?status=` | ADMINISTRADOR, COLABORADOR | Lista |
| `GET /api/docentes/{id}` | ADMINISTRADOR, COLABORADOR | Busca |
| `POST /api/docentes` | ADMINISTRADOR | RF005: cadastra e cria a credencial no ms-seguranca |
| `PUT /api/docentes/{id}` | ADMINISTRADOR | Edita e sincroniza a credencial |
| `PATCH /api/docentes/{id}/inativar` | ADMINISTRADOR | RF006: inativa e bloqueia o login |
| `GET /api/docentes/lote?ids=1,2,3` | autenticado | **Novo**: para os colegas montarem nomes em relatórios/mapa final sem N chamadas |
| `GET /internal/docentes/{id}/resumo` | `X-Internal-Key` | **Novo**: `{id, matricula, nomeCompleto, status}` – ex.: Mapa Final checa se o docente está ATIVO |

### 5.3 Fluxo de cadastro (com compensação – Saga simplificada)
```
POST /api/docentes (admin)
 1. Valida Bean Validation e regras (senha obrigatória, matrícula/e-mail únicos)
 2. Valida o CA: GET {ms-estrutura}/api/centros-academicos/{id}  → 404 vira RecursoNaoEncontradoException
 3. Aplica RF005/RN009: adiciona COLABORADOR e USUARIO aos perfis enviados
 4. @Transactional: salva o docente (saveAndFlush para ter o id)
 5. POST ms-seguranca /internal/credenciais {docenteId, matricula, email, nome, senha, perfis}
      falhou? → lança exceção → rollback do passo 4 → 503 "Serviço de segurança indisponível"
 6. Commit. Se o commit falhar depois do passo 5 → DELETE /internal/credenciais/{id} (compensação)
 7. 201 Created + Location
```
Edição: mesmo esquema com `PUT /internal/credenciais/{id}` (senha só se vier preenchida).
Inativação: `PATCH /internal/credenciais/{id}/status {ativo:false}`.

### 5.4 Estrutura de pacotes
```
ms-docente/src/main/java/br/ucsal/tedund/docente/
├── controller/   DocenteController, DocenteInternoController
├── service/      DocenteService
├── client/       SegurancaClient (@HttpExchange), EstruturaClient (@HttpExchange), ClientsConfig
├── entity/       Docente, EntidadeBase, enums/Perfil, enums/StatusCadastro
├── repository/   DocenteRepository
├── dto/          DocenteRequest, DocenteResponse, DocenteInativacaoRequest, DocenteResumoResponse
├── security/     SecurityConfig (resource server via JWKS), ChaveInternaFilter
├── config/       AdministradorInicial (docente admin)
└── exception/    GlobalExceptionHandler, ...
```

---

## 6. Plano de execução por fases

### Fase 0 – Alinhamento com a equipe (antes de codar)
- [ ] Fechar D2 (RS256/JWKS ou HS256) e D3 (claims do token, principalmente `id`).
- [ ] Descobrir **qual ms é dono de Centro Acadêmico** (nome, porta, rota `GET /api/centros-academicos/{id}`).
- [ ] Definir quem faz o **API Gateway (8080)** e a auditoria (RF007) — hoje o `AuditoriaInterceptor` grava no mesmo banco.
- [ ] Combinar o valor de `X-Internal-Key` e os nomes dos bancos.
- [ ] Decidir repositório: um repo por serviço ou monorepo com pastas `ms-seguranca/` e `ms-docente/`.

### Fase 1 – Esqueleto dos dois projetos
- [ ] Gerar dois projetos no start.spring.io (Boot 4.1.x, Java 25, Maven): Web MVC, Data JPA, PostgreSQL, Validation, Security, OAuth2 Resource Server, Lombok, Actuator.
- [ ] `server.port=8082` / `8089`, `spring.application.name`, `.env.example` de cada um.
- [ ] `compose.yaml` com Postgres criando `db_seguranca` e `db_docente`.
- [ ] Copiar `exception/` do monólito para os dois.
- [ ] `GET /actuator/health` respondendo nos dois.

### Fase 2 – ms-seguranca
- [ ] Entidade `Credencial` + repositório.
- [ ] `JwtConfig` com par RSA (encoder + decoder) e `JwksController`.
- [ ] `TokenService` com os claims de D3.
- [ ] `AuthService.login` portado do monólito (busca por matrícula, `passwordEncoder.matches`, bloqueio de inativo).
- [ ] `/api/auth/me` lendo do token/credencial.
- [ ] `CredencialService` + `/internal/credenciais` (criar, atualizar, status, excluir) protegidos por `ChaveInternaFilter`.
- [ ] `AdministradorInicial`: cria a credencial do admin (`docenteId` combinado, ex.: 1, matrícula `ADMIN`).
- [ ] Testes: `AuthServiceTest` portado, teste de `/internal` sem chave → 401/403, token gerado é validado pelo JWKS.

### Fase 3 – ms-docente
- [ ] Entidade `Docente` sem senha e com `centroAcademicoId`.
- [ ] `SecurityConfig` como resource server (JWKS) com as regras de `/api/docentes` do monólito.
- [ ] `SegurancaClient` e `EstruturaClient` com `RestClient` (timeouts de conexão/leitura configurados).
- [ ] `DocenteService` portado + sincronização com o ms-seguranca + compensação.
- [ ] Endpoints novos `/api/docentes/lote` e `/internal/docentes/{id}/resumo`.
- [ ] `AdministradorInicial`: cria o docente admin (id 1, CA vindo de `ADMIN_CENTRO_ACADEMICO_ID`) e chama o upsert de credencial com retry.
- [ ] Testes: `DocenteServiceTest` portado com mock dos clients; caso "ms-seguranca fora" → rollback e 503.

### Fase 4 – Integração
- [ ] `compose.yaml` geral com postgres + ms-seguranca + ms-docente (+ gateway e serviços dos colegas quando prontos), usando `depends_on` com healthcheck.
- [ ] Rotas no gateway: `/api/auth/**` → 8082, `/api/docentes/**` → 8089.
- [ ] Teste ponta a ponta com arquivo `.http`: login admin → cadastra docente → login do docente → inativa → login negado (401).
- [ ] Front Angular apontando para o gateway sem mudança de contrato.

### Fase 5 – Entrega
- [ ] README de cada serviço (como rodar, variáveis, endpoints, diagrama).
- [ ] Documentar o contrato do token e os endpoints `/lote` e `/internal/.../resumo` para a equipe.
- [ ] (Opcional) Swagger/OpenAPI com `springdoc-openapi`.

---

## 7. Configuração de referência

**ms-seguranca – `application.properties`**
```properties
spring.application.name=ms-seguranca
server.port=8082
spring.config.import=optional:file:.env[.properties]
spring.datasource.url=jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/db_seguranca
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
app.jwt.emissor=tedund-ms-seguranca
app.jwt.expiracao-minutos=${JWT_EXPIRACAO_MINUTOS:480}
app.interno.chave=${INTERNAL_KEY}
app.admin.senha=${ADMIN_SENHA}
```

**ms-docente – `application.properties`**
```properties
spring.application.name=ms-docente
server.port=8089
spring.config.import=optional:file:.env[.properties]
spring.datasource.url=jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/db_docente
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=${SEGURANCA_URL:http://localhost:8082}/.well-known/jwks.json
app.clients.seguranca-url=${SEGURANCA_URL:http://localhost:8082}
app.clients.estrutura-url=${ESTRUTURA_URL:http://localhost:8083}
app.interno.chave=${INTERNAL_KEY}
app.admin.centro-academico-id=${ADMIN_CENTRO_ACADEMICO_ID:1}
```

**`compose.yaml` (trecho)**
```yaml
services:
  postgres:
    image: postgres:18
    environment:
      POSTGRES_USER: ${DB_USER}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - ./initdb:/docker-entrypoint-initdb.d   # 01-dbs.sql: CREATE DATABASE db_seguranca; CREATE DATABASE db_docente;
      - pgdata:/var/lib/postgresql
    ports: ["127.0.0.1:5432:5432"]
  ms-seguranca:
    build: ./ms-seguranca
    env_file: .env
    environment: { DB_HOST: postgres }
    ports: ["8082:8082"]
    depends_on: [postgres]
  ms-docente:
    build: ./ms-docente
    env_file: .env
    environment: { DB_HOST: postgres, SEGURANCA_URL: http://ms-seguranca:8082 }
    ports: ["8089:8089"]
    depends_on: [postgres, ms-seguranca]
volumes:
  pgdata:
```

---

## 8. Riscos e como tratar

| Risco | Mitigação |
| --- | --- |
| Docente criado sem credencial (ou o contrário) | Rollback + compensação (seção 5.3); `POST /internal/credenciais` idempotente (upsert por `docenteId`) |
| ms-seguranca fora do ar no cadastro | Timeout curto no `RestClient`, resposta 503 clara; (opcional) Resilience4j com retry |
| Outros ms ainda buscando docente por e-mail | Contrato D3: usar o claim `id` do token |
| CORS/filtro de origem duplicado em vários ms | Centralizar no gateway; se não houver gateway, copiar `OrigemFrontEndFilter` para cada ms |
| Reiniciar o ms-seguranca invalida tokens (chave RSA em memória) | Carregar a chave de arquivo/variável na entrega |
| Auditoria (RF007) deixou de ser local | Combinar com o dono da auditoria: chamada REST `POST /internal/auditoria` ou fila (RabbitMQ) |
