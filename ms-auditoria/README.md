# ms-auditoria

Microsserviço responsável pelo registro e pela consulta dos logs de auditoria do TED.

## Contrato

- Porta: `8081`
- Nome no Eureka: `ms-auditoria`
- Banco exclusivo: PostgreSQL `auditoria_db`
- Registro interno: `POST /auditorias`
- Consulta administrativa: `GET /auditorias`

O contrato de consulta é compatível com o Front-End Angular:

`conteudo`, `pagina`, `tamanho`, `totalElementos`, `totalPaginas`.

### Registrar uma operação

O API Gateway deve chamar este endpoint após concluir uma operação de escrita
(`POST`, `PUT`, `PATCH` ou `DELETE`), enviando os dados da operação:

```http
POST /auditorias
Authorization: Bearer <JWT>
Content-Type: application/json
```

```json
{
  "usuario": "admin@ucsal.br",
  "perfis": "ADMINISTRADOR",
  "acao": "CADASTRO",
  "recurso": "cursos",
  "registroId": 10,
  "metodo": "POST",
  "caminho": "/api/cursos",
  "statusHttp": 201,
  "sucesso": true
}
```

Valores aceitos em `acao`: `CADASTRO`, `EDICAO`, `INATIVACAO`, `ATIVACAO` e `OUTRA`.

### Consultar os logs

```http
GET /auditorias?usuario=admin&acao=CADASTRO&recurso=cursos&de=2026-12-01&ate=2026-12-31&pagina=0&tamanho=20
Authorization: Bearer <JWT>
```

A consulta exige o perfil `ADMINISTRADOR`. A paginação começa em zero e o tamanho
é limitado a 100 registros por página. A data final (`ate`) inclui o dia inteiro.

## Executar localmente

Pré-requisitos: JDK 25 e Docker.

1. Suba o banco:

   ```bash
   docker compose up -d
   ```

2. Inicie o Service Discovery (Eureka) na porta `8761`.

3. Configure a variável `JWT_SECRET` com exatamente a mesma chave usada pelo
   serviço que emite os tokens (no TED, o `ms-seguranca`/API responsável pelo login).
   A chave deve ter no mínimo 32 caracteres. O emissor esperado é `tedund-api` e
   o token deve conter a claim `perfis`.

4. Execute:

   ```bash
   ./mvnw spring-boot:run
   ```

No Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

O `docker-compose.yml` expõe o PostgreSQL na porta `5433`. As configurações podem
ser sobrescritas por `DB_URL`, `DB_USER`, `DB_PASSWORD` e `EUREKA_URL`.

## Observações de integração

- O Gateway deve encaminhar `GET /api/auditoria` para `GET /auditorias`.
- O Gateway deve enviar o registro para `POST /auditorias` após as operações
  auditáveis, preservando os dados do usuário autenticado.
- O Service Discovery registra o serviço com o nome `ms-auditoria`.
- O microsserviço não deve compartilhar o banco de dados dos demais serviços.
- O endpoint de gravação deve ser acessível somente pela comunicação prevista
  entre Gateway e serviços internos na implantação final. O JWT de usuário, por
  si só, não impede que um cliente autenticado tente enviar registros manualmente;
  para produção, restrinja a gravação com credencial/identidade própria de serviço.
