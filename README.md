# TEDUND2BESNOTT1GR3 — Microsserviços

Versão em microsserviços do **sistema de gestão de disponibilidade docente**: estrutura acadêmica, docentes, grade de horários, disponibilidade e interesses, Mapa Final, relatórios e auditoria.

> **TED da 2ª Unidade — Do monolítico ao microsserviço** · Engenharia de Software · Turma 1 · Grupo 03
> Monólito de origem: [`TEDUND1BESNOTT1GR3_BACK`](https://github.com/lanaajs/TEDUND1BESNOTT1GR3_BACK) + [`TEDUND1BESNOTT1GR3_FRONT`](https://github.com/lanaajs/TEDUND1BESNOTT1GR3_FRONT) (Angular)

Este repositório **reúne os 11 microsserviços do grupo**, cada um em uma pasta, e um `docker-compose.yml` que sobe tudo junto. O desenvolvimento de cada serviço continua no repositório próprio (tabela abaixo). Aqui fica uma cópia do código de cada um, **sem alterações**, no commit indicado.

## Arquitetura

```
                 Front Angular (http://localhost:4200)
                              │
                              ▼
                 API Gateway :8080  ── orquestração, JWT, auditoria
                              │  descobre os serviços pelo nome (lb://...)
                              ▼
              Service Discovery (Eureka) :8761
                              │
   ┌──────────┬──────────┬────┴─────┬──────────┬──────────┐
   ▼          ▼          ▼          ▼          ▼          ▼
segurança  docente  instituição  curso   grade/dispon.  mapa-final · relatórios · auditoria
  :8082     :8089      :8083     :8084   :8085/:8086     :8087       :8088       :8081
   │          │                           │      │         │           │           │
   ▼          ▼                           ▼      ▼         ▼           ▼           ▼
 PostgreSQL próprio de cada serviço (Database per Service)
```

Regras de arquitetura combinadas pelo grupo:
- **Orquestração:** só o API Gateway chama os microsserviços; os microsserviços não chamam uns aos outros.
- **Database per Service:** cada serviço tem o próprio PostgreSQL. Entre serviços não há chave estrangeira, só o id, e o gateway valida as referências antes de gravar.
- **Contrato do monólito:** os caminhos `/api/...` e o JSON das respostas são os mesmos do monólito, para o front Angular não mudar.

## Serviços

| Pasta | Porta | Nome no Eureka | Banco | Responsável | Repositório de origem @ commit |
| --- | --- | --- | --- | --- | --- |
| `service-discovery` | 8761 | — | — | lanaajs | [TEDUND2BESNOTT1GR3_service-discovery](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_service-discovery) @ `c512b50` |
| `api-gateway` | 8080 | `api-gateway` | — | lanaajs | [TEDUND2BESNOTT1GR3_api-gateway](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_api-gateway) @ `e4f401f` |
| `ms-auditoria` | 8081 | `ms-auditoria` | `auditoria_db` | lanaajs | [TEDUND2BESNOTT1GR3_ms-auditoria](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_ms-auditoria) @ `284aa05` |
| `ms-seguranca` | 8082 | `ms-seguranca` | `db_seguranca` | AndreLuisT7 | [ms-seguranca](https://github.com/AndreLuisT7/ms-seguranca) @ `4f9710b` |
| `ms-instituicao` | 8083 | — ¹ | H2 em memória ¹ | EduuA | [TEDUND2BESNOTT1GR3_ms-instituicao](https://github.com/EduuA/TEDUND2BESNOTT1GR3_ms-instituicao) @ `5e9a4ce` |
| `ms-curso` | 8084 | — ¹ | H2 em memória ¹ | EduuA | [TEDUND2BESNOTT1GR3_ms-curso](https://github.com/EduuA/TEDUND2BESNOTT1GR3_ms-curso) @ `7e8ea00` |
| `ms-grade-horarios` | 8085 | `ms-grade-horarios` | `grade_horarios_db` | KaykeQueiroz | [TEDUND2BESNOTT1GR3_ms-grade-horarios](https://github.com/KaykeQueiroz/TEDUND2BESNOTT1GR3_ms-grade-horarios) @ `29a7c1e` |
| `ms-disponibilidade` | 8086 | `ms-disponibilidade` | `disponibilidade_db` | KaykeQueiroz | [TEDUND2BESNOTT1GR3_ms-disponibilidade](https://github.com/KaykeQueiroz/TEDUND2BESNOTT1GR3_ms-disponibilidade) @ `4a54a3c` |
| `ms-mapa-final` | 8087 | `ms-mapa-final` | `mapa_final_db` | Kayss5 | [TEDUND2BESNOTT1GR3_ms-mapa-final](https://github.com/Kayss5/TEDUND2BESNOTT1GR3_ms-mapa-final) @ `9c437da` |
| `ms-relatorios` | 8088 | `ms-relatorios` | `relatorios_db` | Kayss5 | [TEDUND2BESNOTT1GR3_ms-relatorios](https://github.com/Kayss5/TEDUND2BESNOTT1GR3_ms-relatorios) @ `61d59b2` |
| `ms-docente` | 8089 | `ms-docente` | `db_docente` | AndreLuisT7 | [ms-docente](https://github.com/AndreLuisT7/ms-docente) @ `340f08a` |

¹ Ver [Pendências de integração](#pendências-de-integração).

Cada pasta tem o próprio `README.md` com os endpoints e as regras do serviço.

## Como executar

### Com Docker (tudo de uma vez)
Pré-requisito: Docker Desktop (Compose 2.17 ou mais novo).

```sh
cp .env.example .env          # opcional: troque senhas e chaves
docker compose up -d --build  # a primeira vez demora: compila os 11 serviços
docker compose ps             # acompanha os contêineres
```

| Endereço | O que é |
| --- | --- |
| http://localhost:8761 | Painel do Eureka (quais serviços estão registrados) |
| http://localhost:8080/api/... | API Gateway: entrada única do front |
| http://localhost:8081 … 8089 | Cada serviço direto, para testes |

Sobem 18 contêineres: os 11 serviços e 7 PostgreSQL, um por serviço que usa banco. Todos são compilados pelo mesmo Dockerfile embutido no `docker-compose.yml`. Os Dockerfiles que alguns serviços têm na própria pasta continuam valendo para rodar o serviço sozinho, a partir do repositório dele.

Para parar: `docker compose down` (com `-v`, apaga também os dados dos bancos).

### Sem Docker (um serviço pela IDE)
Cada pasta é um projeto Maven independente (JDK 25):

```sh
cd ms-mapa-final
./mvnw spring-boot:run
```

Suba primeiro o `service-discovery`, depois o `api-gateway` e os serviços. Cada serviço precisa do próprio banco: veja o `README.md` e o `compose.yaml` (ou `.env.example`) da pasta.

## Pendências de integração
Levantamento feito na montagem deste repositório (código nos commits da tabela). Como o código de cada serviço foi copiado sem alterações, **cada item deve ser corrigido no repositório do responsável** e depois trazido para cá.

| # | Problema | Efeito | Onde corrigir |
| --- | --- | --- | --- |
| 0 | O `ms-auditoria` **não compila** no `main` (`284aa05`): `AuditoriaController` e `AuditoriaRequest` usam `dto.AcaoAuditoria` e `service.AuditoriaService`, mas esses arquivos não estão no `main`. Eles existem só em commits antigos de outras branches (ex.: `d2528f4`, branch `feature/log_auditoria`). | O serviço não sobe, e o `docker compose up --build` para nele. | Commitar as classes que faltam no `main`. `ms-auditoria` (lanaajs). |
| 1 | O `api-gateway` e o `ms-auditoria` validam o JWT com chave **HMAC (HS256)** e emissor `tedund-api`. O `ms-seguranca` emite JWT **RSA (RS256)** com emissor `tedund-ms-seguranca`, publicando a chave em `/.well-known/jwks.json`. O `ms-docente` já valida por esse JWKS. | O login funciona, mas o gateway responde **401** em todas as outras chamadas. | Combinar um único formato: gateway e auditoria validarem pelo JWKS do `ms-seguranca` (como o `ms-docente`), ou o `ms-seguranca` emitir HS256. `api-gateway`, `ms-auditoria` (lanaajs) e `ms-seguranca` (AndreLuisT7). |
| 2 | `ms-curso` e `ms-instituicao` **não têm o cliente do Eureka**. | O gateway não os encontra: as rotas `lb://ms-curso` e `lb://ms-instituicao` falham (503). | `ms-curso`, `ms-instituicao` (EduuA) |
| 3 | `ms-curso` e `ms-instituicao` expõem `/cursos`, `/disciplinas`, `/ies` e `/centros-academicos`, **sem o prefixo `/api`**. O gateway repassa `/api/cursos/...` sem remover o prefixo. | **404**, mesmo depois de resolver o item 2. | Adicionar `/api` nos controllers ou `StripPrefix=1` nas rotas do gateway. EduuA ou lanaajs. |
| 4 | `ms-curso` e `ms-instituicao` usam **outro modelo de dados** (campos, `DELETE` físico em vez de `PATCH /inativar`) e banco **H2 em memória**, em vez do contrato do monólito e de um PostgreSQL próprio. | As telas de IES, Centro Acadêmico, Curso e Disciplina do front não funcionam, e os dados somem a cada reinício. | `ms-curso`, `ms-instituicao` (EduuA) |
| 5 | O `ms-docente` **chama o `ms-seguranca` diretamente** (sincroniza credenciais em `/internal/**`). | Fere a regra de orquestração (só o gateway chama os serviços). | Decidir em grupo: aceitar como exceção documentada ou mover a sincronização para o gateway. AndreLuisT7. |
| 6 | O gateway **repassa direto** `/api/mapa-final/**` e `/api/relatorios/**`. O `ms-mapa-final` espera o corpo já validado e completo, e o `ms-relatorios` espera `POST` com os dados dos outros serviços (ver o README de cada um). | Cadastro do Mapa Final responde **400**; os relatórios do front (`GET`) não funcionam. | Implementar a orquestração descrita nos READMEs de `ms-mapa-final` e `ms-relatorios`. `api-gateway` (lanaajs), com apoio de Kayss5. |
| 7 | Versões diferentes: `ms-grade-horarios` e `ms-disponibilidade` usam Spring Boot 4.1.2 e Spring Cloud 2025.1.4; os demais, 4.1.3 e 2025.1.5. | Nenhum efeito conhecido, mas convém alinhar. | KaykeQueiroz |
| 8 | O `mvnw` do `ms-grade-horarios` está com quebra de linha CRLF, e o Dockerfile dele não converte (o do `ms-docente` converte). | `docker build` na pasta dele falha com `bad interpreter`. O `docker-compose.yml` daqui contorna isso. | `.gitattributes` com `/mvnw text eol=lf` ou `sed` no Dockerfile. KaykeQueiroz. |

## Estado da compilação
Verificado em 01/12/2026 com JDK 25 (`./mvnw -DskipTests package` em cada pasta):

| Serviço | Compila? |
| --- | --- |
| `service-discovery`, `api-gateway`, `ms-seguranca`, `ms-docente` | sim |
| `ms-instituicao`, `ms-curso` | sim |
| `ms-grade-horarios`, `ms-disponibilidade` | sim |
| `ms-mapa-final`, `ms-relatorios` | sim |
| `ms-auditoria` | **não** (pendência 0) |

Compilar não garante a integração: veja as pendências acima. O `docker-compose.yml` foi validado quanto à estrutura (serviços, portas, dependências e volumes), mas **ainda não foi executado** com o Docker.

## Como atualizar este repositório
Quando um serviço mudar no repositório de origem, substitua a pasta dele pelo código do novo commit e atualize a tabela de serviços. Por exemplo, a partir de um clone atualizado do repositório de origem:

```sh
rm -rf ms-docente && mkdir ms-docente
git -C ../ms-docente archive HEAD | tar -x -C ms-docente
```
