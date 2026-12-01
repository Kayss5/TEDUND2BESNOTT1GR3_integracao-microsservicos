# ms-docente

Microsserviço de **cadastro de docentes** do sistema de disponibilidade docente (TED, Arquitetura de Software).
Extraído do monólito `TEDUND1BESNOTT1GR3_BACK`. Java 25, Spring Boot 4.1.3, PostgreSQL 18. Porta **8089**.

Faz par com o [ms-seguranca](../ms-seguranca) (porta 8082), que guarda a senha (BCrypt) e emite o JWT.

## Responsabilidades
| Rota | Acesso | Descrição |
| --- | --- | --- |
| `GET /api/docentes?status=` | ADMINISTRADOR, COLABORADOR | Lista os docentes |
| `GET /api/docentes/{id}` | ADMINISTRADOR, COLABORADOR | Busca um docente |
| `POST /api/docentes` | ADMINISTRADOR | RF005: cadastra e cria a credencial no ms-seguranca |
| `PUT /api/docentes/{id}` | ADMINISTRADOR | Edita e atualiza a credencial |
| `PATCH /api/docentes/{id}/inativar` | ADMINISTRADOR | RF006: inativa e bloqueia o login |
| `GET /api/docentes/lote?ids=1,2,3` | Qualquer usuário logado | Resumo de vários docentes para os outros microsserviços |
| `GET /internal/docentes/{id}/resumo` | Entre serviços (`X-Internal-Key`) | Resumo de um docente |

O JSON de entrada e saída é o mesmo do monólito, então o front Angular não muda.

**Consistência entre os dois serviços:** o cadastro grava o docente aqui e cria a credencial no ms-seguranca. Se o ms-seguranca falhar, o cadastro é desfeito (rollback) e a credencial é apagada (compensação), e a resposta é **503**. Nada fica pela metade.

## Para os outros microsserviços
- **Quem está logado:** leia o claim `id` do token. Não é preciso buscar no banco de docentes.
- **Nome, matrícula ou status de docentes:** `GET /api/docentes/lote?ids=...`, repassando o token do usuário. Devolve `[{id, matricula, nomeCompleto, centroAcademicoId, status}]`.
- **Validar o token:** copie [JwtConfig.java](src/main/java/com/arq_software_project/docente/security/JwtConfig.java) e configure `app.jwt.emissor` e `app.jwt.jwk-set-uri`, como no `application.properties` deste serviço.

**Centro Acadêmico:** pertence a outro microsserviço. Com `ESTRUTURA_URL` preenchido, o CA é validado em `GET {ESTRUTURA_URL}/api/centros-academicos/{id}` (repassando o token do usuário) e o nome é guardado. Vazio, o id é aceito sem validar.

## Como rodar (ambiente completo no Docker)
Clone os dois repositórios lado a lado:
```
pasta/
├── ms-seguranca/
└── ms-docente/     <- rode os comandos daqui
```
```sh
cp .env.example .env   # preencha DB_USER, DB_PASSWORD, INTERNAL_KEY e ADMIN_SENHA
docker compose up -d --build
```
Isso sobe o PostgreSQL (bancos `db_seguranca` e `db_docente`), o ms-seguranca (8082) e o ms-docente (8089). Ao subir, o ms-docente cria o docente `ADMIN` e a credencial dele. Login: matrícula `ADMIN`, senha `ADMIN_SENHA`.

| Comando | O que faz |
| --- | --- |
| `docker compose ps` | Mostra os 3 containers |
| `docker compose logs -f ms-docente` | Acompanha os logs |
| `docker compose up -d --build ms-docente` | Reconstrói depois de alterar o código |
| `docker compose down` | Para tudo e mantém os dados |
| `docker compose down -v` | Para tudo e apaga banco e chave JWT |

**Pela IDE:** rode `docker compose up -d postgres`, crie um `.env` em cada pasta de serviço e rode `SegurancaApplication` e depois `DocenteApplication`.

**Testes** (H2 em memória, sem Docker): `./mvnw test`

Roteiro de teste manual: [docs/microsservicos.http](docs/microsservicos.http).

## Variáveis (`.env`)
| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `DB_USER`, `DB_PASSWORD` | Sim | Credenciais do PostgreSQL (só valem na primeira criação do volume) |
| `INTERNAL_KEY` | Sim | Chave compartilhada com o ms-seguranca (mínimo de 16 caracteres) |
| `ADMIN_SENHA` | Sim | Senha do administrador inicial |
| `ADMIN_EMAIL` | Não | Padrão `admin@ucsal.br` |
| `ADMIN_CENTRO_ACADEMICO_ID` | Não | CA do admin no serviço dono dos CAs (padrão 1) |
| `SEGURANCA_URL` | Não | Padrão `http://localhost:8082` |
| `ESTRUTURA_URL` | Não | Serviço dono do Centro Acadêmico (ms-instituicao, `http://localhost:8083`); vazio = não valida |
| `FRONTEND_ORIGINS` | Não | Origens liberadas no CORS (padrão `http://localhost:4200`) |
| `EUREKA_ENABLED` | Não | `true` registra o serviço no Service Discovery (padrão `false`) |
| `EUREKA_URL` | Não | Endereço do Eureka pela IDE (padrão `http://localhost:8761/eureka`) |
| `EUREKA_URL_DOCKER` | Não | Endereço do Eureka visto de dentro do Docker (padrão `http://host.docker.internal:8761/eureka`) |

## Service Discovery (Eureka)
O serviço já tem o cliente do Eureka (Spring Cloud 2025.1.5), mas **não se registra** enquanto `EUREKA_ENABLED=false`. Para ligar, com o discovery da equipe rodando na porta 8761:

1. No `.env`, troque para `EUREKA_ENABLED=true`.
2. Reinicie o serviço (no Docker: `docker compose up -d`).
3. Abra http://localhost:8761: `MS-DOCENTE` e `MS-SEGURANCA` devem aparecer como **UP**.

O serviço registra o próprio IP (`prefer-ip-address`). Dentro do Docker esse IP só é alcançável por quem estiver na mesma rede; por isso, o ideal é o discovery e o gateway subirem no mesmo compose dos serviços.

## Observações
- **Windows:** se a pasta do usuário tiver acento (ex.: `C:\Users\Usuário`), o Java não consegue abrir sockets locais e o serviço falha com `Unable to establish loopback connection`. O `main` já aplica o contorno (`jdk.net.unixdomain.tmpdir`).
- O Postgres do monólito também usa a porta 5432: deixe só um dos dois rodando.
- As rotas `/internal/**` não devem ser expostas pelo API Gateway.
- O plano completo e as decisões da equipe estão em [docs/PLANO_MS_SEGURANCA_MS_DOCENTE.md](docs/PLANO_MS_SEGURANCA_MS_DOCENTE.md).
