# API Gateway — TED 2ª Unidade

Ponto único de entrada do front-end Angular e encaminhador/orquestrador das chamadas aos microsserviços. Porta `8080`; registra-se no Eureka como `api-gateway`; não possui banco de dados.

## Rotas

| Caminho recebido | Serviço Eureka |
|---|---|
| `/api/auth/**` | `ms-seguranca` |
| `/api/docentes/**` | `ms-docente` |
| `/api/ies/**`, `/api/centros-academicos/**` | `ms-instituicao` |
| `/api/cursos/**`, `/api/disciplinas/**` | `ms-curso` |
| `/api/horarios-colaborador/**` | `ms-grade-horarios` |
| `/api/horarios-usuario/**`, `/api/interesses-disciplinas/**` | `ms-disponibilidade` |
| `/api/mapa-final/**` | `ms-mapa-final` |
| `/api/relatorios/**` | `ms-relatorios` |
| `/api/auditoria/**` | `ms-auditoria` (reescreve para `/auditorias/**`) |

Os serviços devem anunciar exatamente os nomes indicados em `spring.application.name`. Os endpoints dos serviços, exceto auditoria, devem manter os caminhos `/api/...` definidos pelo contrato da primeira unidade.

## Execução

Inicie primeiro o Eureka e depois os microsserviços e o Gateway. Configure `EUREKA_URL` se o Eureka não estiver em `localhost`.

O filtro global do Gateway registra automaticamente operações `POST`, `PUT`, `PATCH` e `DELETE` (exceto login e a própria auditoria), enviando método, caminho, usuário, perfil e resultado ao `ms-auditoria`. Se a auditoria estiver indisponível, a resposta da operação principal não é bloqueada.

O Gateway valida JWT HS256: defina `JWT_SECRET` com a mesma chave configurada no `ms-seguranca` (mínimo 32 caracteres). O login `POST /api/auth/login` é público; demais rotas exigem token e auditoria exige perfil `ADMINISTRADOR`. Não use a chave padrão em produção.

```powershell
$env:JWT_SECRET="sua-chave-compartilhada-com-32-caracteres-ou-mais"
./mvnw.cmd spring-boot:run
```

Front-end: `http://localhost:8080/api` (sem alteração de URL base).


Consulte `TESTES-MANUAIS.md` para a ordem de inicialização e os testes integrados.
