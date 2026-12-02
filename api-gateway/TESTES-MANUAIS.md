# Roteiro de testes integrados

## Ordem de inicialização

1. PostgreSQL do `ms-auditoria`: `docker compose up -d` (porta host 5433).
2. `service-discovery` (8761).
3. Todos os microsserviços, com os nomes Eureka listados no README do Gateway.
4. `ms-auditoria` e `api-gateway` (8081 e 8080).
5. Angular apontando para `http://localhost:8080/api`.

O JWT é RS256: só o `ms-seguranca` tem a chave privada. `api-gateway` e `ms-auditoria` validam pela chave pública (`SEGURANCA_URL`, padrão `http://localhost:8082`); não há segredo para configurar.

## Verificações

- Abra `http://localhost:8761` e confira o registro de `api-gateway`, `ms-auditoria` e dos demais serviços que estiverem ligados.
- Faça login pelo Angular ou `POST http://localhost:8080/api/auth/login`; login não exige token.
- Com o token de administrador, consulte `GET http://localhost:8080/api/auditoria?pagina=0&tamanho=20`. A resposta deve conter `conteudo`, `pagina`, `tamanho`, `totalElementos` e `totalPaginas`.
- Execute uma operação de escrita em um serviço (por exemplo, cadastrar um curso). Depois consulte a auditoria: deve aparecer o método, caminho, usuário, perfis, ação, status HTTP e resultado.
- Repita sem token: o Gateway deve responder `401`. Tente consultar auditoria com perfil não administrador: deve responder `403`.
- Mapa Final: com um docente, uma disponibilidade ATIVA e uma disciplina ATIVA, `POST http://localhost:8080/api/mapa-final` com `{ "diaHorarioUsuarioId": ..., "disciplinaId": ... }` deve responder `201`. Com ids inexistentes, `404`; com a disponibilidade, o docente ou a disciplina inativos, `409`; sem os campos, `400`.
- Relatórios: `GET http://localhost:8080/api/relatorios/administrador/estrutura` (token de administrador) deve responder `200` com o relatório; o histórico fica em `GET /api/relatorios/emitidos`.
- Desligue um microsserviço e tente acessar sua rota: o Gateway deve informar indisponibilidade, sem encaminhar para outro serviço incorreto.

## Observação

O teste de ponta a ponta depende de os outros oito microsserviços estarem implementados, registrados no Eureka e usando os nomes/caminhos documentados. O Gateway já possui os mapeamentos esperados pelo contrato do front da primeira unidade.
