# TEDUND2BESNOTT1GR3 — Microsserviços

Versão em microsserviços do **sistema de gestão de disponibilidade docente**: estrutura acadêmica, docentes, grade de horários, disponibilidade e interesses, Mapa Final, relatórios e auditoria.

> **TED da 2ª Unidade — Do monolítico ao microsserviço** · Engenharia de Software · Turma 1 · Grupo 03
> Monólito de origem: [`TEDUND1BESNOTT1GR3_BACK`](https://github.com/lanaajs/TEDUND1BESNOTT1GR3_BACK) + [`TEDUND1BESNOTT1GR3_FRONT`](https://github.com/lanaajs/TEDUND1BESNOTT1GR3_FRONT) (Angular)

Este repositório **reúne os 11 microsserviços do grupo**, cada um em uma pasta, e um `docker-compose.yml` que sobe tudo junto. O desenvolvimento de cada serviço continua no repositório próprio (tabela abaixo). Aqui fica uma cópia do código de cada um, no commit indicado.

## Arquitetura

```
                 Front Angular (http://localhost:4200)
                              │
                              ▼
                 API Gateway :8080  ── orquestração, validação do JWT, auditoria
                              │  descobre os serviços pelo nome (lb://...)
                              ▼
              Service Discovery (Eureka) :8761
                              │
   ┌──────────┬──────────┬────┴─────┬──────────┬──────────┐
   ▼          ▼          ▼          ▼          ▼          ▼
segurança  docente  instituição  curso   grade/dispon.  mapa-final · relatórios · auditoria
  :8082     :8089      :8083     :8084   :8085/:8086     :8087       :8088       :8081
   │          │          │          │       │      │         │           │           │
   ▼          ▼          ▼          ▼       ▼      ▼         ▼           ▼           ▼
 PostgreSQL próprio de cada serviço (Database per Service)
```

Regras de arquitetura combinadas pelo grupo:
- **Orquestração:** só o API Gateway chama os microsserviços; os microsserviços não chamam uns aos outros.
- **Database per Service:** cada serviço tem o próprio PostgreSQL. Entre serviços não há chave estrangeira, só o id, e o gateway valida as referências antes de gravar.
- **Contrato do monólito:** os caminhos `/api/...` e o JSON das respostas são os mesmos do monólito, para o front Angular não mudar.
- **Autenticação:** o `ms-seguranca` emite o JWT (RS256). Gateway e serviços validam pela chave pública dele (`/.well-known/jwks.json`).

## Serviços

| Pasta | Porta | Nome no Eureka | Banco | Responsável | Repositório de origem @ commit |
| --- | --- | --- | --- | --- | --- |
| `service-discovery` | 8761 | — | — | lanaajs | [TEDUND2BESNOTT1GR3_service-discovery](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_service-discovery) @ `503f5c7` (README ajustado aqui) |
| `api-gateway` | 8080 | `api-gateway` | — | lanaajs | [TEDUND2BESNOTT1GR3_api-gateway](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_api-gateway) ¹ |
| `ms-auditoria` | 8081 | `ms-auditoria` | `auditoria_db` | lanaajs | [TEDUND2BESNOTT1GR3_ms-auditoria](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_ms-auditoria) @ `c481bba` |
| `ms-seguranca` | 8082 | `ms-seguranca` | `db_seguranca` | AndreLuisT7 | [ms-seguranca](https://github.com/AndreLuisT7/ms-seguranca) @ `4f9710b` |
| `ms-instituicao` | 8083 | `ms-instituicao` | `db_instituicao` | EduuA | [TEDUND2BESNOTT1GR3_ms-instituicao](https://github.com/EduuA/TEDUND2BESNOTT1GR3_ms-instituicao) @ `c343054` |
| `ms-curso` | 8084 | `ms-curso` | `db_curso` | EduuA | [TEDUND2BESNOTT1GR3_ms-curso](https://github.com/EduuA/TEDUND2BESNOTT1GR3_ms-curso) @ `6dd7aeb` |
| `ms-grade-horarios` | 8085 | `ms-grade-horarios` | `grade_horarios_db` | KaykeQueiroz | [TEDUND2BESNOTT1GR3_ms-grade-horarios](https://github.com/KaykeQueiroz/TEDUND2BESNOTT1GR3_ms-grade-horarios) @ `29a7c1e` |
| `ms-disponibilidade` | 8086 | `ms-disponibilidade` | `disponibilidade_db` | KaykeQueiroz | [TEDUND2BESNOTT1GR3_ms-disponibilidade](https://github.com/KaykeQueiroz/TEDUND2BESNOTT1GR3_ms-disponibilidade) @ `4a54a3c` |
| `ms-mapa-final` | 8087 | `ms-mapa-final` | `mapa_final_db` | Kayss5 | [TEDUND2BESNOTT1GR3_ms-mapa-final](https://github.com/Kayss5/TEDUND2BESNOTT1GR3_ms-mapa-final) @ `9c437da` |
| `ms-relatorios` | 8088 | `ms-relatorios` | `relatorios_db` | Kayss5 | [TEDUND2BESNOTT1GR3_ms-relatorios](https://github.com/Kayss5/TEDUND2BESNOTT1GR3_ms-relatorios) @ `61d59b2` |
| `ms-docente` | 8089 | `ms-docente` | `db_docente` | AndreLuisT7 | [ms-docente](https://github.com/AndreLuisT7/ms-docente) @ `340f08a` |

¹ O `api-gateway` foi ajustado **direto neste repositório** (PR #1, `a83a9a2`): a orquestração do Mapa Final e dos Relatórios e o filtro de auditoria ainda não estão no repositório individual (`b2d72f3`). A versão daqui é a mais nova.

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

Sobem 20 contêineres: os 11 serviços e 9 PostgreSQL, um por serviço que usa banco. Todos são compilados pelo mesmo Dockerfile embutido no `docker-compose.yml`. Os Dockerfiles que alguns serviços têm na própria pasta continuam valendo para rodar o serviço sozinho, a partir do repositório dele.

Login: `POST http://localhost:8080/api/auth/login` com a matrícula `ADMIN` e a senha `ADMIN_SENHA` do `.env` (padrão `admin12345`). O administrador é criado pelo `ms-docente` na primeira subida.

Para parar: `docker compose down` (com `-v`, apaga também os dados dos bancos).

### Sem Docker (um serviço pela IDE)
Cada pasta é um projeto Maven independente (JDK 25):

```sh
cd ms-mapa-final
./mvnw spring-boot:run
```

Suba primeiro o `service-discovery` e o `ms-seguranca`, depois o `api-gateway` e os serviços. Cada serviço precisa do próprio banco: veja o `README.md` e o `compose.yaml` (ou `.env.example`) da pasta.

## Pendências de integração
Revisado em 03/12/2026, com o código nos commits da tabela. Cada item deve ser corrigido no repositório do responsável e depois trazido para cá.

### Em aberto

| # | Problema | Efeito | Onde corrigir |
| --- | --- | --- | --- |
| A | `ms-curso` e `ms-instituicao` ainda usam **campos diferentes dos do monólito**. Curso tem `nome`/`cargaHoraria` (no monólito: `sigla`, `descricao`, `turnos`, `coordenador`, `centroAcademicoId`). Disciplina tem `nome` (monólito: `sigla`, `descricao`). IES tem `cnpj`/`endereco` (monólito: `emailCentral`, `telefoneCentral`, `nomeReitor`, `proReitorias`). | As telas de Curso, Disciplina e IES do front não batem com a API. Curso sem `centroAcademicoId` não aparece no relatório de estrutura. No Mapa Final e nos relatórios, a sigla e a descrição da disciplina saem vazias. | `ms-curso`, `ms-instituicao` (EduuA) |
| B | A grade de horários devolve quem cadastrou como `cadastradoPorId`/`cadastradoPorNome`. O `ms-relatorios` espera `docenteId` em cada horário. | `GET /api/relatorios/colaborador/dias-horarios` responde **400** (o campo `docenteId` é obrigatório). | Aceitar os dois nomes no `ms-relatorios` (Kayss5) ou renomear na grade (KaykeQueiroz). |
| C | O `ms-docente` **chama o `ms-seguranca` diretamente** (sincroniza credenciais em `/internal/**`). | Fere a regra de orquestração (só o gateway chama os serviços). | Decidir em grupo: aceitar como exceção documentada ou mover a sincronização para o gateway. AndreLuisT7. |
| D | Versões diferentes: `ms-grade-horarios` e `ms-disponibilidade` usam Spring Boot 4.1.2 e Spring Cloud 2025.1.4; os demais, 4.1.3 e 2025.1.5. | Nenhum efeito conhecido, mas convém alinhar. | KaykeQueiroz |
| E | O `mvnw` do `ms-grade-horarios` está com quebra de linha CRLF, e o Dockerfile dele não converte. | `docker build` na pasta dele falha com `bad interpreter`. O `docker-compose.yml` daqui contorna isso. | `.gitattributes` com `/mvnw text eol=lf` ou `sed` no Dockerfile. KaykeQueiroz. |
| F | O `api-gateway` tem dois `SecurityConfig.java`: o ativo, em `com/arq_software_project/apigateway/config/` (JWKS/RS256), e um antigo, em `src/main/java/config/` (HS256), que não é carregado por estar fora do pacote da aplicação. | Nenhum efeito; código morto que confunde quem lê. | Apagar o antigo. lanaajs. |
| G | A orquestração e o filtro de auditoria do gateway estão só neste repositório (nota ¹). | O repositório individual do gateway ficou desatualizado. | Levar as mudanças do PR #1 para o repositório do gateway. lanaajs. |

### Resolvidas desde a primeira versão
- `ms-auditoria` não compilava (faltavam `AcaoAuditoria` e `AuditoriaService`): resolvido em `c481bba`.
- JWT incompatível (HS256 × RS256): gateway, auditoria, curso e instituição agora validam o RS256 do `ms-seguranca` pelo JWKS.
- `ms-curso` e `ms-instituicao` sem Eureka, sem o prefixo `/api`, com H2 e com `DELETE` físico: agora usam Eureka, `/api/...`, PostgreSQL próprio e `PATCH /{id}/inativar`.
- Gateway sem orquestração do Mapa Final e dos Relatórios: implementada (`MapaFinalOrquestradorController` e `RelatoriosOrquestradorController`), seguindo o contrato dos READMEs dos dois serviços.

## Estado da compilação
Verificado em 03/12/2026 com JDK 25 (`./mvnw -DskipTests package` em cada pasta): **os 11 serviços compilam.**

Compilar não garante a integração: veja as pendências acima. O `docker-compose.yml` foi validado quanto à estrutura (serviços, portas, dependências, volumes e chaves duplicadas), mas **ainda não foi executado** com o Docker.

## Como atualizar este repositório
Quando um serviço mudar no repositório de origem, substitua a pasta dele pelo código do novo commit e atualize a tabela de serviços. Por exemplo, a partir de um clone atualizado do repositório de origem:

```sh
rm -rf ms-docente && mkdir ms-docente
git -C ../ms-docente archive HEAD | tar -x -C ms-docente
```

Atenção com o `api-gateway`: a versão daqui está à frente do repositório individual (nota ¹). Substituir a pasta pelo repositório individual apagaria a orquestração.
