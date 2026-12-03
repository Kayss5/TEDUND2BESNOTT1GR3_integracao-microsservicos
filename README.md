# TEDUND2BESNOTT1GR3 — Microsserviços

Versão em microsserviços do **sistema de gestão de disponibilidade docente**: estrutura acadêmica, docentes, grade de horários, disponibilidade e interesses, Mapa Final, relatórios e auditoria.

> **TED da 2ª Unidade — Do monolítico ao microsserviço** · Engenharia de Software · Turma 1 · Grupo 03
> Monólito de origem: [`TEDUND1BESNOTT1GR3_BACK`](https://github.com/lanaajs/TEDUND1BESNOTT1GR3_BACK) + [`TEDUND1BESNOTT1GR3_FRONT`](https://github.com/lanaajs/TEDUND1BESNOTT1GR3_FRONT) (Angular)

Este repositório **reúne os 11 microsserviços do grupo**, cada um em uma pasta, e um `docker-compose.yml` que sobe tudo junto. Cada serviço também tem o próprio repositório (tabela abaixo). A versão daqui é a **integrada**: além do código de origem, recebeu os ajustes necessários para os serviços funcionarem juntos e com o front sem alterações (ver [Ajustes de integração](#ajustes-de-integração-feitos-neste-repositório)).

## Arquitetura

```
                 Front Angular (http://localhost:4200)
                              │
                              ▼
                 API Gateway :8080  ── orquestração, validação do JWT, perfis de acesso, auditoria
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
- **Orquestração:** só o API Gateway chama os microsserviços; os microsserviços não chamam uns aos outros (exceção em aberto: pendência 1).
- **Database per Service:** cada serviço tem o próprio PostgreSQL. Entre serviços não há chave estrangeira, só o id, e o gateway valida as referências antes de gravar.
- **Contrato do monólito:** os caminhos `/api/...` e o JSON das respostas são os mesmos do monólito, para o front Angular não mudar.
- **Autenticação:** o `ms-seguranca` emite o JWT (RS256, com as claims `id`, `nome`, `matricula` e `perfis`). Gateway e serviços validam pela chave pública dele (`/.well-known/jwks.json`). O gateway aplica as mesmas regras de perfil do monólito.

### O que o gateway orquestra

| Caminho | O que o gateway faz antes de chamar o serviço |
| --- | --- |
| `POST/PUT /api/cursos`, `/api/docentes` | Confere no `ms-instituicao` se o Centro Acadêmico existe e envia o nome (`centroAcademicoNome`) |
| `POST /api/horarios-colaborador` | Preenche quem cadastrou (`cadastradoPorId`/`Nome`) com o usuário do token |
| `POST /api/horarios-usuario` | Preenche o docente (token) e a grade ativa do dia (`ms-grade-horarios`) |
| `GET /api/horarios-usuario/minhas`, `GET /api/interesses-disciplinas/meus` | Filtra pelo docente do token |
| `POST /api/interesses-disciplinas` | Preenche o docente (token) e confere no `ms-curso` que a disciplina existe e está ativa |
| `POST/PUT /api/mapa-final`, `PATCH .../ativar` | Regra 8.1.1: disponibilidade, docente e disciplina existem e estão ativos; envia os dados de exibição |
| `GET /api/relatorios/...` | Busca os dados nos serviços donos e faz `POST` no `ms-relatorios`, que monta o relatório |

Os demais caminhos são repassados direto ao serviço dono.

## Serviços

| Pasta | Porta | Nome no Eureka | Banco | Responsável | Repositório de origem @ commit |
| --- | --- | --- | --- | --- | --- |
| `service-discovery` | 8761 | — | — | lanaajs | [TEDUND2BESNOTT1GR3_service-discovery](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_service-discovery) @ `503f5c7` ² |
| `api-gateway` | 8080 | `api-gateway` | — | lanaajs | [TEDUND2BESNOTT1GR3_api-gateway](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_api-gateway) @ `b2d72f3` ¹ ² |
| `ms-auditoria` | 8081 | `ms-auditoria` | `auditoria_db` | lanaajs | [TEDUND2BESNOTT1GR3_ms-auditoria](https://github.com/lanaajs/TEDUND2BESNOTT1GR3_ms-auditoria) @ `c481bba` |
| `ms-seguranca` | 8082 | `ms-seguranca` | `db_seguranca` | AndreLuisT7 | [ms-seguranca](https://github.com/AndreLuisT7/ms-seguranca) @ `4f9710b` |
| `ms-instituicao` | 8083 | `ms-instituicao` | `db_instituicao` | EduuA | [TEDUND2BESNOTT1GR3_ms-instituicao](https://github.com/EduuA/TEDUND2BESNOTT1GR3_ms-instituicao) @ `c343054` ² |
| `ms-curso` | 8084 | `ms-curso` | `db_curso` | EduuA | [TEDUND2BESNOTT1GR3_ms-curso](https://github.com/EduuA/TEDUND2BESNOTT1GR3_ms-curso) @ `6dd7aeb` ² |
| `ms-grade-horarios` | 8085 | `ms-grade-horarios` | `grade_horarios_db` | KaykeQueiroz | [TEDUND2BESNOTT1GR3_ms-grade-horarios](https://github.com/KaykeQueiroz/TEDUND2BESNOTT1GR3_ms-grade-horarios) @ `29a7c1e` ² |
| `ms-disponibilidade` | 8086 | `ms-disponibilidade` | `disponibilidade_db` | KaykeQueiroz | [TEDUND2BESNOTT1GR3_ms-disponibilidade](https://github.com/KaykeQueiroz/TEDUND2BESNOTT1GR3_ms-disponibilidade) @ `4a54a3c` ² |
| `ms-mapa-final` | 8087 | `ms-mapa-final` | `mapa_final_db` | Kayss5 | [TEDUND2BESNOTT1GR3_ms-mapa-final](https://github.com/Kayss5/TEDUND2BESNOTT1GR3_ms-mapa-final) @ `9c437da` |
| `ms-relatorios` | 8088 | `ms-relatorios` | `relatorios_db` | Kayss5 | [TEDUND2BESNOTT1GR3_ms-relatorios](https://github.com/Kayss5/TEDUND2BESNOTT1GR3_ms-relatorios) @ `61d59b2` ² |
| `ms-docente` | 8089 | `ms-docente` | `db_docente` | AndreLuisT7 | [ms-docente](https://github.com/AndreLuisT7/ms-docente) @ `340f08a` ² |

¹ A orquestração do Mapa Final e dos Relatórios e o filtro de auditoria foram feitos direto neste repositório (PR #1, `a83a9a2`) e ainda não estão no repositório individual do gateway.
² Ajustado neste repositório: ver [Ajustes de integração](#ajustes-de-integração-feitos-neste-repositório).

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

Sobem 20 contêineres: os 11 serviços e 9 PostgreSQL, um por serviço que usa banco. Todos são compilados pelo mesmo Dockerfile embutido no `docker-compose.yml`.

Login: `POST http://localhost:8080/api/auth/login` com `{ "matricula": "ADMIN", "senha": "<ADMIN_SENHA>" }` (padrão `admin12345`). O administrador é criado pelo `ms-docente` na primeira subida; a UCSAL e o primeiro Centro Acadêmico (id 1), pelo `ms-instituicao`.

Para parar: `docker compose down` (com `-v`, apaga também os dados dos bancos).

### Teste de ponta a ponta
Com tudo no ar, o script abaixo espera os serviços aparecerem no Eureka e percorre o sistema pelo gateway, como o front faria: cadastros, login do docente, grade, disponibilidade, interesses, Mapa Final, os 5 relatórios, permissões e auditoria. Mostra `[OK]` ou `[FALHA]` em cada passo.

```powershell
powershell -ExecutionPolicy Bypass -File scripts\testar-integracao.ps1
```

### Sem Docker (um serviço pela IDE)
Cada pasta é um projeto Maven independente (JDK 25):

```sh
cd ms-mapa-final
./mvnw spring-boot:run
```

Suba primeiro o `service-discovery` e o `ms-seguranca`, depois o `api-gateway` e os serviços. Cada serviço precisa do próprio banco: veja o `README.md` e o `compose.yaml` (ou `.env.example`) da pasta.

## Ajustes de integração feitos neste repositório
Para o sistema funcionar junto e com o front sem alterações, estas pastas foram ajustadas aqui em 03/12/2026. **Cada responsável deve levar as mudanças da sua pasta para o próprio repositório**, para os dois não divergirem.

| Pasta | O que mudou | Por quê |
| --- | --- | --- |
| `api-gateway` | Novos controllers de orquestração: `CursoOrquestradorController`, `DocenteOrquestradorController`, `GradeHorariosOrquestradorController`, `DisponibilidadeOrquestradorController`, `InteresseOrquestradorController`, mais `Requisicoes` e `ReferenciaCentroAcademico`. Rotas correspondentes removidas do `application.yaml`. | Grade, disponibilidade e interesses esperam o docente do token e dados de outros serviços. Curso e docente precisam ter o Centro Acadêmico validado. Faltavam `/minhas` e `/meus`, que o front usa. |
| `api-gateway` | Regras de perfil do monólito no `SecurityConfig` (ex.: só ADMINISTRADOR cadastra IES; só USUARIO lança disponibilidade). | Grade, disponibilidade, Mapa Final e Relatórios não aplicavam regra nenhuma. |
| `api-gateway` | Removidos `filter/AuditoriaGlobalFilter.java` e o `SecurityConfig` antigo em `src/main/java/config/`. | O filtro antigo auditava cada escrita duas vezes (junto com o `AuditoriaWebFilter`). O `SecurityConfig` antigo não era carregado. |
| `api-gateway` | Novo teste `OrquestracaoGatewayTest` (15 casos). | Cobre o que o gateway envia a cada serviço e as respostas 401, 403, 404 e 409. |
| `ms-curso`, `ms-instituicao` | DTOs, entidades, services e controllers com os **campos do monólito**: IES (`sigla`, `emailCentral`, `nomeReitor`, `proReitorias`...), Centro Acadêmico (`emailCentral`, `telefoneCentral`...), Curso (`sigla`, `turnos`, `coordenador`, `centroAcademicoId`/`Nome`), Disciplina (`sigla`, `descricao`, `cursoSigla`). `PATCH /ies/{id}/ativar`. Erros com `erros` por campo. Testes reescritos (18 e 19 casos). Segurança, Eureka e PostgreSQL mantidos. | As telas do front e os relatórios dependem desses campos. |
| `ms-docente` | `DocenteRequest` aceita `centroAcademicoNome`, enviado pelo gateway. No compose, `ESTRUTURA_URL` fica vazio. | Assim o ms-docente não chama o ms-instituicao (o gateway valida o CA). |
| `ms-relatorios` | Aceita `cadastradoPorId` como sinônimo de `docenteId` nos horários. Também está no repositório de origem (Kayss5). | É o nome que a grade de horários usa (e o front também). |
| `ms-grade-horarios`, `ms-disponibilidade` | Spring Boot 4.1.3 e Spring Cloud 2025.1.5. Na grade, `mvnw` com quebra de linha LF e `.gitattributes` com `/mvnw text eol=lf`. | Alinhar com os demais serviços. Com CRLF, o `docker build` na pasta da grade falhava. |
| `service-discovery` | Removido o teste órfão `src/test/java/com/arq_software_project/service_discovery/ServiceDiscoveryApplicationTests.java` (sobra da troca do pacote para `discovery`). | Ele falhava (`Unable to find a @SpringBootConfiguration`) e derrubava o `mvnw verify`. |
| raiz | `docker-compose.yml` (bancos de curso e instituição, JWKS, `ESTRUTURA_URL`), `.env.example` e `scripts/testar-integracao.ps1`. | Subir e testar tudo junto. |

## Pendências

| # | Problema | Efeito | Onde corrigir |
| --- | --- | --- | --- |
| 1 | O `ms-docente` **chama o `ms-seguranca` diretamente** para criar e atualizar a credencial de login (`/internal/credenciais`, com chave interna). | Fere a regra "os microsserviços não chamam uns aos outros". Funciona, mas é uma exceção à arquitetura. | **Decisão do grupo**: documentar como exceção (credencial é parte do cadastro do docente) ou mover para o gateway, o que muda o cadastro de docentes e a criação do administrador em 3 serviços. AndreLuisT7, lanaajs. |
| 2 | Os repositórios individuais estão atrás desta versão nas pastas marcadas com ² na tabela. | Se alguém copiar a pasta do repositório individual para cá, perde os ajustes. | Cada responsável leva os ajustes para o próprio repositório. |

## Estado dos testes
Verificado em 03/12/2026 com JDK 25 (`./mvnw verify` em cada pasta): **os 11 serviços compilam e todos os testes passam (121 testes).**

| Serviço | Testes | Serviço | Testes |
| --- | --- | --- | --- |
| `service-discovery` | 1 | `ms-grade-horarios` | 10 |
| `api-gateway` | 16 | `ms-disponibilidade` | 4 |
| `ms-auditoria` | 1 | `ms-mapa-final` | 13 |
| `ms-seguranca` | 11 | `ms-relatorios` | 11 |
| `ms-instituicao` | 18 | `ms-docente` | 17 |
| `ms-curso` | 19 | | |

Os testes de cada serviço rodam isolados (H2 em memória, serviços vizinhos simulados).

**Sistema completo:** em 03/12/2026 o `docker compose up` subiu os 20 contêineres (Docker Desktop com 4 GB de memória) e o `scripts/testar-integracao.ps1` passou nos **26 passos, sem falhas**: cadastros com validação do Centro Acadêmico, login do docente, grade, disponibilidade (dentro e fora da grade), interesses, Mapa Final (incluindo o 409 de horário ocupado), os 5 relatórios e o histórico, permissões (401 e 403) e auditoria.

Observações sobre o Docker:
- Cada serviço Java está limitado a 320 MB de heap (`JAVA_TOOL_OPTIONS` no Dockerfile do compose). Sem isso, as 11 JVMs subindo juntas esgotavam a memória e alguns serviços caíam com a conexão do banco expirada.
- Os serviços têm `restart: on-failure`: se um cair na subida, o Docker tenta de novo.
- O build usa um cache compartilhado do Maven: a primeira vez baixa as dependências (alguns minutos), e as seguintes reaproveitam o cache.

## Como atualizar este repositório
Quando um serviço mudar no repositório de origem, substitua a pasta dele pelo código do novo commit e atualize a tabela de serviços. Por exemplo, a partir de um clone atualizado do repositório de origem:

```sh
rm -rf ms-mapa-final && mkdir ms-mapa-final
git -C ../ms-mapa-final archive HEAD | tar -x -C ms-mapa-final
```

**Atenção:** antes de substituir uma pasta marcada com ² (ou o `api-gateway`), confirme que o repositório de origem já tem os ajustes daqui. Senão, eles se perdem.
