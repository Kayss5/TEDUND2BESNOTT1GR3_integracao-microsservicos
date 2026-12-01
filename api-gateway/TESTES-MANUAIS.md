# Roteiro de testes integrados

## Ordem de inicialização

1. PostgreSQL do `ms-auditoria`: `docker compose up -d` (porta host 5433).
2. `service-discovery` (8761).
3. Todos os microsserviços, com os nomes Eureka listados no README do Gateway.
4. `ms-auditoria` e `api-gateway` (8081 e 8080).
5. Angular apontando para `http://localhost:8080/api`.

Defina a mesma variável `JWT_SECRET` nos processos `ms-seguranca`, `ms-auditoria` e `api-gateway`. O valor local padrão existe apenas para facilitar execução em ambiente de desenvolvimento; em integração, todos devem usar um segredo compartilhado configurado fora do Git.

## Verificações

- Abra `http://localhost:8761` e confira o registro de `api-gateway`, `ms-auditoria` e dos demais serviços que estiverem ligados.
- Faça login pelo Angular ou `POST http://localhost:8080/api/auth/login`; login não exige token.
- Com o token de administrador, consulte `GET http://localhost:8080/api/auditoria?pagina=0&tamanho=20`. A resposta deve conter `conteudo`, `pagina`, `tamanho`, `totalElementos` e `totalPaginas`.
- Execute uma operação de escrita em um serviço (por exemplo, cadastrar um curso). Depois consulte a auditoria: deve aparecer o método, caminho, usuário, perfis, ação, status HTTP e resultado.
- Repita sem token: o Gateway deve responder `401`. Tente consultar auditoria com perfil não administrador: deve responder `403`.
- Desligue um microsserviço e tente acessar sua rota: o Gateway deve informar indisponibilidade, sem encaminhar para outro serviço incorreto.

## Observação

O teste de ponta a ponta depende de os outros oito microsserviços estarem implementados, registrados no Eureka e usando os nomes/caminhos documentados. O Gateway já possui os mapeamentos esperados pelo contrato do front da primeira unidade.
