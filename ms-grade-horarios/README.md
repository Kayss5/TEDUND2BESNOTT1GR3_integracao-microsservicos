# ms-grade-horarios

API para cadastrar, consultar e inativar horários de colaboradores por semestre, de segunda a sábado.

Java 25 · Spring Boot 4.1.2 · Spring Cloud 2025.1.4 · PostgreSQL 17

## Executar

```sh
cp .env.example .env
docker compose up --build -d
```

API: `http://localhost:8085/api/horarios-colaborador`. PostgreSQL: porta `5445`, banco `grade_horarios_db`.

O serviço se registra no Eureka em `http://localhost:8761/eureka/`. Para execução independente, defina `EUREKA_ENABLED=false` no `.env`.

Para executar pelo Maven, inicie o banco e a aplicação:

```sh
docker compose up -d postgres
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd`. A execução pelo Maven não carrega o `.env`; configure as variáveis no terminal ou na IDE.

## Endpoints

Todos usam o prefixo `/api/horarios-colaborador`.

| Método | Caminho | Função |
| --- | --- | --- |
| POST | (prefixo) | Cadastrar horário (201) |
| GET | (prefixo)`?semestre=&dia=&status=` | Listar com filtros opcionais |
| GET | `/{id}` | Buscar por ID |
| PATCH | `/{id}/inativar` | Inativar um horário |
| PATCH | `/inativacao-dia?semestre=&dia=` | Inativar os horários ativos do dia no semestre |

Exemplo de cadastro:

```json
{
  "dia": "SEGUNDA",
  "horarioInicio": "19:00",
  "horarioFim": "20:40",
  "semestre": "2026.2",
  "cadastradoPorId": 1,
  "cadastradoPorNome": "Coordenador"
}
```

O gateway autentica o colaborador e informa seu ID e nome. A resposta inclui os dados enviados, `id`, `status` e `dataCadastramento`.

## Regras

- Dias permitidos: `SEGUNDA`, `TERCA`, `QUARTA`, `QUINTA`, `SEXTA` e `SABADO`.
- Início anterior ao fim. Horários aceitam `HH:mm` ou `HH:mm:ss`, sem frações de segundo.
- Somente um horário ativo com o mesmo semestre, dia, início e fim, inclusive em cadastros simultâneos.
- A inativação preserva o histórico e permite cadastrar novamente o mesmo horário.
- Semestre e nome do colaborador são gravados sem espaços nas pontas.
- Erros usam `ProblemDetail`: 400 para validação, 404 para ID inexistente e 409 para conflito.

O Hibernate cria ou atualiza a tabela. Na inicialização, `schema-postgresql.sql` garante a unicidade dos horários ativos. Se um banco antigo contiver duplicidades ativas, a aplicação falha ao criar o índice; os registros precisam ser revisados antes de reiniciar.

## Configuração

Os padrões estão em `.env.example` e `application.yaml`.

| Variável | Padrão |
| --- | --- |
| `SERVER_PORT` | `8085` |
| `DB_PORT` | `5445` |
| `DB_NAME` | `grade_horarios_db` |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` |
| `EUREKA_ENABLED` | `true` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` |
| `EUREKA_DOCKER_URL` | `http://host.docker.internal:8761/eureka/` |
| `EUREKA_DOCKER_HOSTNAME` | `localhost` |

Se o gateway estiver no Docker, use `EUREKA_DOCKER_HOSTNAME=host.docker.internal`.

## Testar

```sh
./mvnw verify
```

Os testes usam H2 em memória, sem depender de PostgreSQL ou Eureka. Cobrem cadastro, filtros, inativação, validação, persistência dos segundos e cadastros simultâneos. Para chamadas manuais, use `requests.http`.
