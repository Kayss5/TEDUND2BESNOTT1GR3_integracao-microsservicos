# ms-relatorios

Microsserviço de **relatórios** do sistema: estrutura acadêmica e docentes (administrador), dias/horários e mapa de disponibilidade (colaborador) e o relatório do próprio docente (usuário). Também guarda o **histórico** de cada relatório emitido.

> Parte do **TED da 2ª Unidade — Do monolítico ao microsserviço** · Grupo 03 · composição por orquestração.

- Repositório: `TEDUND2BESNOTT1GR3_ms-relatorios`
- Porta: **8088** · Nome no Eureka: `ms-relatorios` · Banco próprio: `relatorios_db` (PostgreSQL, porta **5438**)
- Java 25 · Spring Boot 4.1.3 · Spring Cloud 2025.1.5

## Responsabilidade
- **Entidade:** `RelatorioEmitido` (tipo, quem emitiu, semestre, data e o conteúdo em JSON). É só inserção e leitura.
- **Origem no monólito:** `RelatorioAdministradorService`, `RelatorioColaboradorService`, `RelatorioUsuarioService` e os controllers e DTOs de relatório.
- **Chamado por:** somente o API Gateway. **Este serviço não chama nenhum outro microsserviço.**

### Como funciona sem chamar outros serviços
No monólito, os relatórios faziam `JOIN` entre tabelas de vários domínios. Agora cada domínio tem o próprio banco, e um microsserviço não pode chamar outro. A solução segue a orquestração:

1. O front faz `GET /api/relatorios/...` no **gateway**, como antes.
2. O gateway busca os dados nos serviços donos (IES, cursos, docentes, horários...).
3. O gateway faz `POST` no **mesmo caminho** neste serviço, com esses dados no corpo.
4. Este serviço liga os registros **pelos ids**, monta o relatório no mesmo formato do monólito, grava no histórico e responde.

Ou seja, o `JOIN` que era feito no banco passou a ser feito em memória aqui, sobre os dados enviados pelo gateway.

## Endpoints

| Método | Caminho | Relatório | Resposta (igual ao monólito) |
| --- | --- | --- | --- |
| POST | `/api/relatorios/administrador/estrutura` | 5.1 IES → Centro Acadêmico → Curso | `RelatorioEstruturaResponse` |
| POST | `/api/relatorios/administrador/docentes` | 5.2 docentes com o CA | `RelatorioDocentesResponse` |
| POST | `/api/relatorios/colaborador/dias-horarios` | RF014 grade do colaborador | `RelatorioDiasHorariosResponse` |
| POST | `/api/relatorios/colaborador/mapa-disponibilidade` | RF015 mapa de disponibilidade | `MapaDisponibilidadeResponse` |
| POST | `/api/relatorios/usuario` | RF018 relatório do docente logado | `RelatorioUsuarioResponse` |
| GET | `/api/relatorios/emitidos?tipo=ESTRUTURA` | histórico (mais recentes primeiro; `tipo` opcional) | lista sem o conteúdo |
| GET | `/api/relatorios/emitidos/{id}` | um relatório emitido | com o conteúdo completo |

Tipos do histórico: `ESTRUTURA`, `DOCENTES`, `DIAS_HORARIOS`, `MAPA_DISPONIBILIDADE` e `USUARIO`.

## Orquestração no API Gateway
Para cada `GET` do front, o gateway monta o corpo abaixo e faz `POST` aqui. Listas ausentes são tratadas como vazias. Os registros podem vir com campos a mais (o JSON que os serviços já devolvem): só os campos listados são usados.

| GET do front | Dados que o gateway busca | Corpo do POST |
| --- | --- | --- |
| `/administrador/estrutura` | IES e CAs (`ms-instituicao`), cursos (`ms-curso`) | `emitidoPor`, `ies[]`, `centrosAcademicos[]`, `cursos[]` |
| `/administrador/docentes` | docentes (serviço de docente), CAs (`ms-instituicao`) | `emitidoPor`, `docentes[]`, `centrosAcademicos[]` |
| `/colaborador/dias-horarios?semestre=&status=` | horários do colaborador (serviço de disponibilidade), docentes | `semestre`, `status`, `emitidoPor`, `horarios[]`, `docentes[]` |
| `/colaborador/mapa-disponibilidade?semestre=` | disponibilidades e interesses (serviço de disponibilidade), docentes, disciplinas (`ms-curso`) | `semestre`, `emitidoPor`, `disponibilidades[]`, `interesses[]`, `docentes[]`, `disciplinas[]` |
| `/usuario?semestre=` | o docente logado, as disponibilidades e os interesses dele, disciplinas | `emitidoPor`, `semestre`, `docente`, `disponibilidades[]`, `interesses[]`, `disciplinas[]` |

`emitidoPor` é o usuário do token (no monólito era `Principal.getName()`).

Campos usados de cada registro:

| Registro | Campos (obrigatórios em **negrito**) |
| --- | --- |
| IES | **id**, sigla, nome, status |
| Centro Acadêmico | **id**, nome, status, iesId |
| Curso | **id**, sigla, descricao, status, centroAcademicoId |
| Disciplina | **id**, sigla, descricao |
| Docente | **id**, matricula, nomeCompleto, email, status, motivoInatividade, centroAcademicoId |
| Horário / disponibilidade | **id**, **docenteId** (ou `cadastradoPorId`, como vem da grade), semestre, **dia**, **horarioInicio**, **horarioFim**, status |
| Interesse | id, **docenteId**, **disciplinaId**, semestre, **prioridade** |

Exemplo (estrutura):

```json
{
  "emitidoPor": "admin@ucsal.br",
  "ies": [{ "id": 1, "sigla": "UCSAL", "nome": "Universidade Católica do Salvador", "status": "ATIVO" }],
  "centrosAcademicos": [{ "id": 10, "nome": "CCET", "status": "ATIVO", "iesId": 1 }],
  "cursos": [{ "id": 100, "sigla": "ADS", "descricao": "Análise e Desenvolvimento de Sistemas", "status": "ATIVO", "centroAcademicoId": 10 }]
}
```

As mesmas regras do monólito continuam aqui: filtro por semestre, mapa de disponibilidade só com disponibilidades ATIVAS de docentes ATIVOS, interesses ordenados por prioridade (RN008) e ordenação de SEG a SAB.

Rota no gateway: as rotas `GET /api/relatorios/**` são orquestradas (não é repasse direto). O histórico (`/api/relatorios/emitidos/**`) pode ser repassado direto para `lb://ms-relatorios`.

## Como executar
Pré-requisitos: JDK 25 e Docker.

```sh
docker compose up -d        # PostgreSQL deste serviço na porta 5438
./mvnw spring-boot:run      # sobe na porta 8088 e se registra no Eureka (8761)
```

Variáveis opcionais: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` e `EUREKA_URL`.

## Testes
```sh
./mvnw test
```
São testes de unidade de cada relatório (agrupamento, ordenação, filtros, ligação por id) e de integração com H2 em memória (perfil `test`): contrato HTTP, validação (400) e gravação e leitura do histórico.
