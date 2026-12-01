# ms-mapa-final

Microsserviço do **Mapa Final (item 8)**: o vínculo definitivo entre docente, disciplina e dia/horário no semestre, montado a partir das disponibilidades lançadas pelos docentes.

> Parte do **TED da 2ª Unidade — Do monolítico ao microsserviço** · Grupo 03 · composição por orquestração.

- Repositório: `TEDUND2BESNOTT1GR3_ms-mapa-final`
- Porta: **8087** · Nome no Eureka: `ms-mapa-final` · Banco próprio: `mapa_final_db` (PostgreSQL, porta **5437**)
- Java 25 · Spring Boot 4.1.3 · Spring Cloud 2025.1.5

## Responsabilidade
- **Entidade:** `MapaFinal` (semestre, data de geração, status). Não há exclusão física, só inativação (RN007).
- **Origem no monólito:** `MapaFinalController`, `MapaFinalService`, `MapaFinalRepository` e a entidade `MapaFinal`.
- **Chamado por:** somente o API Gateway. **Este serviço não chama nenhum outro microsserviço.**

### Referências a outros serviços (só o id, sem chave estrangeira)
No monólito, `MapaFinal` tinha três `@ManyToOne`. Aqui essas entidades moram em outros serviços. Por isso a tabela guarda só os ids, mais uma cópia dos dados de exibição que o gateway envia depois de validar.

| Campo | Serviço dono | Cópia guardada aqui |
| --- | --- | --- |
| `diaHorarioUsuarioId` | serviço de disponibilidade | `semestre`, `dia`, `horarioInicio`, `horarioFim` |
| `docenteId` | serviço de docente | `docenteNome`, `matricula` |
| `disciplinaId` | `ms-curso` | `disciplinaSigla`, `disciplinaDescricao` |

### Regras de negócio
| Regra | Quem valida |
| --- | --- |
| Um horário de docente só pode estar em **um** registro ATIVO do mapa | este serviço (409) |
| Horário de fim depois do de início | este serviço (409) |
| Disponibilidade, docente e disciplina existem e estão **ATIVOS** (8.1.1) | **API Gateway**, antes de gravar |

## Endpoints
Mesmos caminhos do monólito. As respostas têm o mesmo JSON, então o front Angular não muda.

| Método | Caminho | Descrição |
| --- | --- | --- |
| GET | `/api/mapa-final?semestre=2027.1&status=ATIVO` | Lista do semestre, ordenada por dia, horário e docente (`status` é opcional) |
| GET | `/api/mapa-final/{id}` | Um registro (o gateway usa antes de reativar) |
| POST | `/api/mapa-final` | Cadastra (201) |
| PUT | `/api/mapa-final/{id}` | Edita (troca a disciplina e/ou o horário) |
| PATCH | `/api/mapa-final/{id}/inativar` | Inativa |
| PATCH | `/api/mapa-final/{id}/ativar` | Reativa (409 se o horário já foi ocupado por outro registro) |

Corpo do POST/PUT, **enviado pelo gateway**:

```json
{
  "diaHorarioUsuarioId": 10,
  "disciplinaId": 5,
  "docenteId": 1,
  "semestre": "2027.1",
  "dia": "SEGUNDA",
  "horarioInicio": "19:00",
  "horarioFim": "21:00",
  "docenteNome": "Ana Souza",
  "matricula": "M1",
  "disciplinaSigla": "ESW",
  "disciplinaDescricao": "Engenharia de Software"
}
```

Os erros seguem o padrão do monólito (`ProblemDetail`): 400 com `erros` por campo, 404 e 409 com `detail`.

## Orquestração no API Gateway
O front continua mandando só `{ "diaHorarioUsuarioId", "disciplinaId" }`, como no monólito. O gateway faz:

**POST `/api/mapa-final` e PUT `/api/mapa-final/{id}`**
1. Busca a disponibilidade pelo `diaHorarioUsuarioId` no serviço de disponibilidade. Se não existir, responde 404. Se estiver INATIVA, responde 409 com "A disponibilidade escolhida está inativa".
2. Busca o docente da disponibilidade (`docenteId`) no serviço de docente. Se estiver INATIVO, responde 409 com "O docente está inativo".
3. Busca a disciplina pelo `disciplinaId` no `ms-curso` (`GET /api/disciplinas/{id}`). Se não existir, responde 404. Se estiver INATIVA, responde 409 com "A disciplina está inativa".
4. Chama este serviço com o corpo completo acima e devolve a resposta ao front.

**PATCH `/api/mapa-final/{id}/ativar`**
1. `GET /api/mapa-final/{id}` neste serviço, para obter `diaHorarioUsuarioId`, `docenteId` e `disciplinaId`.
2. Repete as validações 1 a 3 acima.
3. Chama `PATCH /api/mapa-final/{id}/ativar`.

**GET e PATCH `/inativar`:** repasse direto, sem orquestração.

Rota no gateway: `Path=/api/mapa-final/**` → `lb://ms-mapa-final`.

## Como executar
Pré-requisitos: JDK 25 e Docker.

```sh
docker compose up -d        # PostgreSQL deste serviço na porta 5437
./mvnw spring-boot:run      # sobe na porta 8087 e se registra no Eureka (8761)
```

Variáveis opcionais: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` e `EUREKA_URL`.

## Testes
```sh
./mvnw test
```
Rodam com H2 em memória (perfil `test`), sem precisar de PostgreSQL nem do Eureka. Cobrem as regras de horário ocupado, inativar/reativar, ordenação, filtros e o contrato HTTP (201, 400, 404, 409).
