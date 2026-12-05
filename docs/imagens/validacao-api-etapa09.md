# Validação local da API

Execução em 5 de dezembro de 2026, com Java 21.0.13.1, Maven 3.9.16, Docker Engine 29.8.2 e Docker Compose 5.5.1.

O serviço `mongodb` com a imagem `mongo:8.0.38` apresentou estado `healthy`. A porta `127.0.0.1:27017` respondeu. A sessão autenticada no banco `sate` confirmou a função `readWrite` nesse banco, `ping: 1` e `listCollections: 1`. O volume nomeado `sate-etapa09_mongodb-data` estava montado em `/data/db` e a autenticação continuou funcionando após parar e reativar o serviço com o mesmo volume.

O Spring Boot 3.5.16 abriu a porta 8080 tanto com Maven quanto com o JAR executável.

| Requisição | HTTP | Resultado |
| --- | --- | --- |
| `GET /actuator/health` | 200 | `{"status":"UP"}` |
| `GET /api/v1/status` | 200 | `{"name":"SATE","version":"0.1.0","module":"api-odm","status":"RUNNING"}` |
| `GET /v3/api-docs` | 200 | OpenAPI 3.1.0, título SATE — API REST e operação `GET /api/v1/status` |
| `GET /swagger-ui/index.html` | 200 | Página Swagger UI |
| `GET /actuator/env` | 404 | Endpoint indisponível |

Durante a execução do JAR, parar o MongoDB produziu HTTP 503 com `{"status":"DOWN"}`. Com o MongoDB reativado, o mesmo processo voltou a responder HTTP 200 com `{"status":"UP"}`.

Os relatórios do Maven registraram 62 testes Desktop, dois unitários da API, quatro de contexto HTTP e um de integração MongoDB em projeto Compose separado na porta 27018. Todos passaram, sem falhas, erros ou ignorados.

[Captura real do Swagger UI](swagger-ui-etapa09.png).
