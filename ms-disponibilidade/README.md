# ms-disponibilidade

Microsserviço de disponibilidade dos docentes e interesse em disciplinas, desenvolvido para o TED da 2ª unidade, grupo 03.

Utiliza Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.4 e PostgreSQL. A aplicação atende na porta `8086` e se registra no Eureka como `ms-disponibilidade`.

## Estrutura

O código fica em `src/main/java/disponibilidade`:

```text
disponibilidade/
├── MsDisponibilidadeApplication.java
├── controller/
├── dto/
├── entity/
├── enums/
├── exception/
├── repository/
└── service/
```

Os controllers recebem as requisições, os services aplicam as regras de negócio e os repositories acessam o banco. A configuração fica em `src/main/resources/application.yaml`. Os testes seguem o mesmo pacote em `src/test/java` e usam H2.

## Executar

Para executar pelo Docker, é necessário ter o Docker Desktop aberto. O JDK e o Maven usados na compilação ficam na imagem de build.

No PowerShell, a partir da raiz do repositório:

```powershell
Copy-Item .env.example .env
docker compose up --build -d
docker compose logs -f api
```

O Compose sobe a API na porta `8086` e o PostgreSQL na porta `5446`. A API espera o banco ficar disponível antes de iniciar. A construção da imagem executa os testes automatizados e gera o JAR.

Para usar o Eureka, inicie o `service-discovery` na porta `8761`. Dentro do Docker, o endereço usado é `http://host.docker.internal:8761/eureka/`. Para testar apenas este microsserviço, defina `EUREKA_ENABLED=false` no arquivo `.env` antes de subir os contêineres.

O PostgreSQL fica disponível em `localhost:5446`, com o banco `disponibilidade_db`. O usuário e a senha padrão são `postgres`.

Para parar os contêineres:

```powershell
docker compose stop
```

### Executar pela IDE ou pelo Maven

Essa alternativa exige o JDK 25 instalado. Suba apenas o banco e execute a aplicação localmente:

```powershell
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

Se a API já estiver rodando no Docker, pare esse serviço com `docker compose stop api` antes de usar a mesma porta localmente. No Linux ou macOS, use `./mvnw` no lugar de `.\mvnw.cmd`.

## Configuração

| Variável | Valor padrão |
| --- | --- |
| `SERVER_PORT` | `8086` |
| `DB_PORT` | `5446` |
| `DB_NAME` | `disponibilidade_db` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` |
| `EUREKA_ENABLED` | `true` (Docker) |
| `EUREKA_DOCKER_URL` | `http://host.docker.internal:8761/eureka/` |

O Docker Compose lê o arquivo `.env` e repassa as configurações para os contêineres. A API usa `postgres:5432` para se conectar ao banco pela rede interna do Docker. A porta `5446` é usada para acesso a partir da máquina.

Na execução local pelo Maven ou pela IDE, o Java não lê o `.env` automaticamente. Nesse caso, defina as variáveis no terminal ou na configuração da IDE. Para executar sem Eureka pelo Maven, use `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--eureka.client.enabled=false"`.

## Endpoints

| Método | Caminho | Operação |
| --- | --- | --- |
| POST | `/api/horarios-usuario` | Cadastrar disponibilidade |
| GET | `/api/horarios-usuario` | Listar por semestre, docente e status |
| GET | `/api/horarios-usuario/{id}` | Buscar disponibilidade |
| PATCH | `/api/horarios-usuario/{id}/inativar` | Inativar disponibilidade |
| POST | `/api/interesses-disciplinas` | Cadastrar interesse |
| GET | `/api/interesses-disciplinas` | Listar por semestre e docente |

O arquivo `requests.http` contém exemplos de requisições. Os cadastros retornam `201`. Erros de validação retornam `400`, recursos não encontrados retornam `404` e violações de regras de negócio retornam `409`.

## Regras

- O horário de início deve ser anterior ao de fim.
- A disponibilidade deve estar contida em um horário ativo da grade do mesmo dia e semestre. A grade é recebida no campo `gradeAtiva` da requisição.
- Não pode haver disponibilidade ativa repetida para o mesmo docente, dia, intervalo e semestre.
- O docente não pode repetir o interesse na mesma disciplina e semestre.
- A prioridade do interesse deve estar entre 1 e 5.
- As disponibilidades são listadas por dia da semana e horário. Os interesses são listados por prioridade.

## Testes e compilação

```powershell
.\mvnw.cmd verify
```

Os testes usam um banco em memória e não precisam do PostgreSQL nem do Eureka. O JAR é gerado em `target/`.

Para testar os endpoints com a aplicação e o PostgreSQL em execução:

```powershell
.\scripts\testar-api.ps1
```

O roteiro executa 75 casos de cadastro, consulta, filtros, ordenação, inativação e validação de dados. Cada execução usa um identificador de docente diferente e cria registros fictícios com o nome `Docente Teste API`.

O resultado de cada requisição aparece no terminal. O resumo e as respostas ficam salvos em `target/testes-api/ultimo-resultado.json`. O projeto oferece apenas a API, sem interface web.
