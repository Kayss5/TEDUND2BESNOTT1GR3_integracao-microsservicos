# Service Discovery — Eureka Server

Servidor de descoberta de serviços do TED da 2ª Unidade. Mantém o registro das instâncias dos microsserviços e permite que o API Gateway as encontre pelo `spring.application.name`.

- Porta: `8761`
- Painel: http://localhost:8761
- Endpoint de registro: http://localhost:8761/eureka/
- Java configurado no projeto: 25
- Não possui banco de dados.

## Como executar

```powershell
./mvnw.cmd spring-boot:run
```

O Eureka Server não se registra nele mesmo e não busca um registro remoto. Os clientes devem configurar `eureka.client.service-url.defaultZone=http://localhost:8761/eureka/`.

## Serviços previstos

`api-gateway`, `ms-seguranca`, `ms-docente`, `ms-instituicao`, `ms-curso`, `ms-grade-horarios`, `ms-disponibilidade`, `ms-mapa-final`, `ms-relatorios` e `ms-auditoria`.
=======
- Repositório: `TEDUND2BESNOTT1GR3_service-discovery` 
- Porta: **8761** · Nome: `service-discovery` · **Sem banco**
- Java 25 · Spring Boot 4.1.3

## Responsabilidade
- **Entidades:** — (mantém apenas o registro de instâncias, em memória)
- **Origem no monólito:** — (componente novo da arquitetura distribuída)
- **Chamado por:** todos os serviços (registro e heartbeat) e pelo API Gateway (consulta do registro)
