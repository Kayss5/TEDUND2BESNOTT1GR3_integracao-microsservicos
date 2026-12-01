# ms-seguranca

Microsserviço de **login, senha (BCrypt) e JWT** do sistema de disponibilidade docente (TED, Arquitetura de Software).
Extraído do monólito `TEDUND1BESNOTT1GR3_BACK`. Java 25, Spring Boot 4.1.3, PostgreSQL 18. Porta **8082**.

Faz par com o [ms-docente](../ms-docente) (porta 8089), que é o dono do cadastro dos docentes e mantém as credenciais aqui.

## Responsabilidades
- `POST /api/auth/login`: login por matrícula e senha; devolve os dados do usuário e o token JWT.
- `GET /api/auth/me`: dados de quem está logado.
- `PATCH /api/auth/senha`: o próprio usuário troca a senha (`{senhaAtual, novaSenha}`).
- `GET /.well-known/jwks.json`: chave **pública** para os outros microsserviços validarem o token.
- `/internal/credenciais/**`: API interna usada pelo ms-docente (cabeçalho `X-Internal-Key`); não deve ser exposta pelo gateway.

A senha só existe aqui, como hash BCrypt. Matrícula, e-mail, nome, perfis e status são uma cópia mantida pelo ms-docente, para o login não depender de outro serviço.

## Token JWT (contrato com a equipe)
- Assinatura **RS256**; só este serviço tem a chave privada.
- Emissor (`iss`): `tedund-ms-seguranca`. Validade: `JWT_EXPIRACAO_MINUTOS` (padrão 480).
- Claims: `sub` (e-mail), `id` (id do docente), `matricula`, `nome`, `perfis` (`ADMINISTRADOR`, `COLABORADOR`, `USUARIO`).

Para validar o token em outro microsserviço, copie o `JwtConfig.java` do ms-docente e configure:
```properties
app.jwt.emissor=tedund-ms-seguranca
app.jwt.jwk-set-uri=http://localhost:8082/.well-known/jwks.json
```
Para saber quem está logado, leia o claim `id`: `((Number) jwt.getClaim("id")).longValue()`.

## Como rodar

**Ambiente completo (recomendado):** use o `compose.yaml` do repositório ms-docente, com os dois repositórios clonados lado a lado.

**Só este serviço no Docker:**
```sh
cp .env.example .env   # preencha DB_USER, DB_PASSWORD e INTERNAL_KEY
docker compose up -d --build
```

**Pela IDE:** suba um PostgreSQL com o banco `db_seguranca`, crie o `.env` nesta pasta e rode `SegurancaApplication` (ou `./mvnw spring-boot:run`).

**Testes** (H2 em memória, sem Docker):
```sh
./mvnw test
```

## Variáveis (`.env`)
| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `DB_USER`, `DB_PASSWORD` | Sim | Credenciais do PostgreSQL |
| `DB_HOST`, `DB_PORT` | Não | Padrão `localhost` e `5432` |
| `INTERNAL_KEY` | Sim | Chave compartilhada com o ms-docente (mínimo de 16 caracteres) |
| `JWT_ARQUIVO_CHAVE` | Não | Onde fica o par de chaves RSA (padrão `./chaves/jwt-rsa.json`, gerado na primeira execução; nunca versionar) |
| `JWT_EXPIRACAO_MINUTOS` | Não | Validade do token (padrão 480) |
| `FRONTEND_ORIGINS` | Não | Origens do front liberadas no CORS (padrão `http://localhost:4200`) |
| `EUREKA_ENABLED` | Não | `true` registra o serviço no Service Discovery (padrão `false`) |
| `EUREKA_URL` | Não | Endereço do Eureka pela IDE (padrão `http://localhost:8761/eureka`) |
| `EUREKA_URL_DOCKER` | Não | Endereço do Eureka visto de dentro do Docker (padrão `http://host.docker.internal:8761/eureka`) |

## Service Discovery (Eureka)
O serviço já tem o cliente do Eureka (Spring Cloud 2025.1.5), mas **não se registra** enquanto `EUREKA_ENABLED=false`. Com o discovery da equipe rodando na porta 8761, troque para `EUREKA_ENABLED=true` no `.env`, reinicie e confira em http://localhost:8761 se `MS-SEGURANCA` aparece como **UP**.

## Observações
- **Windows:** se a pasta do usuário tiver acento (ex.: `C:\Users\Usuário`), o Java não consegue abrir sockets locais e o Tomcat falha com `Unable to establish loopback connection`. O `main` já aplica o contorno (`jdk.net.unixdomain.tmpdir`).
- Um token já emitido continua válido até expirar, mesmo se o docente for inativado; o login e o `/api/auth/me` já recusam docentes inativos.
- O plano completo e as decisões da equipe estão em [docs/PLANO_MS_SEGURANCA_MS_DOCENTE.md](docs/PLANO_MS_SEGURANCA_MS_DOCENTE.md). Roteiro de teste manual: [docs/microsservicos.http](docs/microsservicos.http).
