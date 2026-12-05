# Guia da API REST

A API executa independentemente do Desktop. O pacote `br.ufg.sate.api` contém a classe de inicialização, `config` contém os metadados OpenAPI e a verificação MongoDB e `controller` contém o endpoint de identificação. Spring Boot 3.5.16 gerencia Spring Web, Spring Data MongoDB, Validation, Actuator e Spring Boot Test. O Swagger UI vem de springdoc-openapi 2.8.9. O plugin Maven na mesma versão do Spring Boot produz um JAR executável. [Matriz de compatibilidade do springdoc](https://springdoc.org/v2/faq.html#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot).

## Executar em desenvolvimento

Use Java 21, Maven 3.9.x, Docker Engine e Docker Compose. Na raiz, copie o exemplo com `Copy-Item .env.example .env` no PowerShell. Edite o arquivo para usar credenciais locais distintas e mantenha-o fora do Git. A conta administrativa inicial vive em `admin`. O script de inicialização cria a conta da aplicação com `readWrite` exclusivamente no banco configurado, `sate` por padrão.

```powershell
docker version
docker compose version
docker compose config --quiet
docker compose up -d --wait mongodb
docker compose ps
```

A imagem oficial `mongo:8.0.38` publica `127.0.0.1:27017` e persiste `/data/db` no volume `mongodb-data` do projeto. O healthcheck autentica com a conta da aplicação e executa `ping`. A política `unless-stopped` permite reinício do serviço. Os scripts da imagem executam somente na primeira inicialização de um volume de dados vazio. Alterar o `.env` em um volume inicializado exige atualizar as contas no MongoDB com autorização administrativa. Preserve o volume e os dados existentes.

O Compose lê o `.env`, enquanto o Maven e o Java recebem a URI pelo ambiente do processo. Os comandos a seguir carregam as chaves simples definidas no exemplo e codificam usuário e senha para a URI. Use valores sem aspas no arquivo para este roteiro.

```powershell
$local = Get-Content .env -Raw | ConvertFrom-StringData
$mongoUser = [uri]::EscapeDataString($local.SATE_MONGO_APP_USER)
$mongoPassword = [uri]::EscapeDataString($local.SATE_MONGO_APP_PASSWORD)
$mongoDatabase = $local.SATE_MONGO_DATABASE
$mongoPort = $local.SATE_MONGO_PORT
$env:SATE_MONGODB_URI = "mongodb://${mongoUser}:${mongoPassword}@127.0.0.1:${mongoPort}/${mongoDatabase}?authSource=${mongoDatabase}&serverSelectionTimeoutMS=2000&connectTimeoutMS=2000"
mvn -pl api-odm spring-boot:run
```

O perfil padrão é `dev`. `SPRING_PROFILES_ACTIVE` altera o perfil, `SATE_HTTP_ADDRESS` e `SATE_HTTP_PORT` controlam o servidor, e `SATE_API_VERSION` altera a versão exibida. Preserve o endereço padrão `127.0.0.1` para execução local. Use dados fictícios. A autenticação dos clientes HTTP está reservada para uma etapa futura.

Para empacotar e executar em outro processo com a mesma variável de conexão, use:

```powershell
mvn -pl api-odm -am clean package
java -jar api-odm/target/sate-api-odm-0.1.0.jar
```

## Requisições HTTP

```powershell
curl.exe -i http://127.0.0.1:8080/actuator/health
curl.exe -i http://127.0.0.1:8080/api/v1/status
curl.exe -i http://127.0.0.1:8080/v3/api-docs
curl.exe -i http://127.0.0.1:8080/swagger-ui/index.html
```

O Actuator responde HTTP 200 com `{"status":"UP"}` quando o ping funciona, ou HTTP 503 com `{"status":"DOWN"}` diante de uma falha de acesso. Apenas a saúde é exposta, sem detalhes internos. A identificação responde com `{"name":"SATE","version":"0.1.0","module":"api-odm","status":"RUNNING"}`. Essa rota indica que o servidor HTTP responde. Os endpoints de negócio RF13 a RF20 e a integração RF21 a RF27 pertencem a etapas futuras.

## Testes

`mvn clean test` executa testes unitários e testes de contexto HTTP com MongoDB simulado. A suíte real é optativa e usa uma segunda porta e um projeto Compose separado. Com as variáveis `$mongoUser` e `$mongoPassword` do roteiro anterior, execute:

```powershell
$env:SATE_MONGO_PORT = '27018'
$env:SATE_MONGO_DATABASE = 'sate_test_local'
docker compose -p sate-it up -d --wait mongodb
$env:SATE_MONGODB_TEST_URI = "mongodb://${mongoUser}:${mongoPassword}@127.0.0.1:27018/sate_test_local?authSource=sate_test_local&serverSelectionTimeoutMS=2000"
mvn -pl api-odm -am -Pmongo-it verify
docker compose -p sate-it stop mongodb
Remove-Item Env:SATE_MONGODB_TEST_URI, Env:SATE_MONGO_PORT, Env:SATE_MONGO_DATABASE
```

O Failsafe exige um banco com prefixo `sate_test_` antes de executar o ping. A suíte valida a saúde e não escreve nem remove dados. Use Ctrl+C no processo da API e `docker compose stop mongodb` para encerrar o serviço de desenvolvimento mantendo o volume. Limpe a URI da sessão com `Remove-Item Env:SATE_MONGODB_URI`.

## Representações documentais previstas

O [modelo documental](diagramas/modelo-documental.md) define `clientes`, `equipamentos`, `tecnicos`, `servicos` e `ordens_servico`. A ordem incorpora o diagnóstico e os itens e preserva os valores históricos.

- UUIDs canônicos podem ser mapeados como `String` com `@MongoId(FieldType.STRING)` para a identidade e campos textuais para referências. Se o domínio ODM mantiver os tipos Java como `UUID`, avalie conversão específica por propriedade ou mapeamento explícito de texto para UUID. O UUID nativo do driver usa representação binária.
- Propriedades monetárias podem manter `BigDecimal` com `@Field(targetType = FieldType.DECIMAL128)`. Verifique a precisão e os limites do Decimal128 antes de definir conversores adicionais.
- O mapeamento nativo de `Instant` para BSON Date mantém UTC e precisão de milissegundos. Avalie normalizar o instante no domínio se for necessário comparar objetos antes e depois de persistir.
- O mapeamento nativo de enum para texto armazena o nome. Mantenha os nomes persistidos estáveis.

Os documentos, índices, repositórios e conversores definitivos ficam para a etapa 10. [Mapeamento do Spring Data MongoDB](https://docs.spring.io/spring-data/mongodb/reference/mongodb/mapping/mapping.html).

[Resultados da validação local e captura do Swagger UI](imagens/validacao-api-etapa09.md).
