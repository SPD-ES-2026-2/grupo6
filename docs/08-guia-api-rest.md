# Guia da API REST

A API executa independentemente do Desktop. O pacote `br.ufg.sate.api` contém a inicialização. Os subpacotes `model`, `repository`, `service`, `dto`, `mapper`, `controller`, `exception` e `config` separam persistência, regras, contratos e HTTP. Spring Boot 3.5.16 gerencia Spring Web, Spring Data MongoDB, Validation, Actuator e Spring Boot Test. O Swagger UI vem de springdoc-openapi 2.8.9. O plugin Maven na mesma versão do Spring Boot produz um JAR executável. [Matriz de compatibilidade do springdoc](https://springdoc.org/v2/faq.html#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot).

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

O Actuator responde HTTP 200 com `{"status":"UP"}` quando o ping funciona, ou HTTP 503 com `{"status":"DOWN"}` diante de uma falha de acesso. Apenas a saúde é exposta, sem detalhes internos. A identificação responde com `{"name":"SATE","version":"0.1.0","module":"api-odm","status":"RUNNING"}`. Essa rota indica que o servidor HTTP responde. RF13 a RF20 estão disponíveis nas rotas abaixo. RF21 a RF27 pertencem à entrega de integração.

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

## Endpoints de negócio

| Requisito | Método e recurso sob `/api/v1` | Resultado |
| --- | --- | --- |
| RF13 | `POST /clientes`, `GET /clientes`, `GET /clientes/{id}` | Cadastra, lista e consulta. Filtros `cpf` exato com ou sem máscara e `nome` por trecho. |
| RF14 | `POST /equipamentos`, `GET /equipamentos`, `GET /equipamentos/{id}` | Cadastra com proprietário existente. Filtros `clienteId` e `numeroSerie` exato. |
| RF15 | `POST /ordens-servico` | Abre ordem com UUID novo, data UTC, estado ABERTA e total 0,00. |
| RF16 | `GET /ordens-servico`, `GET /ordens-servico/{id}` | Lista e consulta a composição persistida. Filtros `clienteId`, `equipamentoId`, `tecnicoId` e `status`. |
| RF17 | `GET /ordens-servico/{id}/status` | Exibe a situação persistida. |
| RF18 | `GET /ordens-servico/{id}/diagnostico`, `GET /ordens-servico/{id}/itens` | Diagnóstico disponível com 200, ausente com 204. Itens são uma lista, vazia na abertura. |
| RF19 | `GET /ordens-servico/{id}`, `GET /ordens-servico/{id}/orcamento` | Total persistido na ordem. Orçamento retorna 204 enquanto estiver sem itens. |
| RF20 | `GET /equipamentos/{id}/historico` | Ordens do equipamento, da mais recente à mais antiga, incluindo solicitações abertas. |
| Consultas complementares | `GET /tecnicos`, `GET /tecnicos/{id}`, `GET /servicos`, `GET /servicos/{id}` | Busca cadastral somente para leitura, com filtro `nome` e, para técnicos, `especialidade`. |

Abra [exemplos-api.http](exemplos-api.http) num cliente HTTP de IDE ou replique os corpos no seu cliente. Execute as inclusões na ordem do arquivo para encadear os UUIDs. Os filtros se combinam por interseção. Buscas por nome e especialidade ignoram caixa e mantêm os acentos. Listas sem correspondência retornam 200 com `[]`. O histórico de um equipamento inexistente retorna 404. As ordenações usam nome para clientes, técnicos e catálogo, tipo/marca/modelo para equipamentos e data de abertura decrescente para ordens. O UUID resolve empates.

Cada criação retorna HTTP 201 com o caminho do recurso em `Location`. Entradas inválidas, campos JSON desconhecidos ou UUID fora do formato permitido retornam 400. Entidades e referências inexistentes retornam 404. Duplicidade retorna 409, indisponibilidade do MongoDB retorna 503 e uma falha inesperada retorna 500. Os erros usam `application/problem+json`. Quando há erro de Bean Validation, a propriedade `campos` identifica os campos sem reproduzir seus valores. O CPF é textual, com onze dígitos e zeros à esquerda, como no Desktop. Telefone e e-mail são obrigatórios.

## Autoridade de escrita e integridade

A API cria clientes, equipamentos e solicitações. Os DTOs de entrada rejeitam atributos técnicos como status, técnico, diagnóstico, itens, conclusão e valor total. O Desktop mantém a autoridade sobre o cadastro técnico e o catálogo e, após a abertura, sobre a evolução do atendimento. A presença desses dados no MongoDB depende de uma origem autorizada na integração futura. Os cenários com dados completos nesta entrega usam fixtures em banco isolado.

A política futura atribui alterações de cadastros ao sistema que originou o UUID. Nesta etapa, a API expõe somente criação e consulta de cadastros. PUT e DELETE retornam 405 nas rotas de detalhe. A ausência de exclusão física e de transferência de propriedade protege o histórico sem exigir coordenação concorrente entre coleções. A API verifica o proprietário antes de inserir equipamento e o equipamento e seu proprietário antes de abrir ordem. Escritas externas diretas podem contornar essas verificações. O Compose usa MongoDB standalone, sem garantia de transação multidocumento. A gravação de uma ordem com sua composição num único documento é atômica. Escrita técnica condicional e reconciliação de referências ficam para o fluxo de integração.

## Modelo e índices

| Coleção | Índices além de `_id` |
| --- | --- |
| `clientes` | `cpf_unico` em `cpf`, único |
| `equipamentos` | `equipamento_cliente` em `clienteId` e `equipamento_serie` em `numeroSerie`, ambos não únicos |
| `ordens_servico` | Compostos por equipamento, técnico ou status com `dataAbertura` decrescente. Multikey em `itens.servicoId`. |
| `tecnicos`, `servicos` | Índice `_id` do MongoDB |

A configuração habilita a criação de índices pelo Spring Data na inicialização. Dados preexistentes com CPF repetido impedem a criação do índice único e a inicialização falha. Identifique e reconcilie os registros antes de iniciar novamente. A aplicação preserva os documentos e o volume. O número de série tem índice de busca sem unicidade.

Todos os IDs e referências são UUIDs canônicos em BSON String, inclusive `_id`. O diagnóstico e os itens usam campo `id` interno e pertencem à ordem. `BigDecimal` com duas casas é validado na faixa de centavos inteiros de 64 bits do SQLite e mapeado para Decimal128. Itens preservam seu preço histórico, e o total deve coincidir com seus subtotais. Datas usam `Instant` e BSON Date com precisão de milissegundos. Estados são nomes textuais. O limite de entrada da descrição da solicitação é de 4.000 caracteres. A futura operação técnica de importação deve reservar espaço para a composição abaixo do limite BSON de 16 MiB.

O perfil `mongo-it` verifica o nome efetivo do banco antes de inicializar o contexto e recusa nomes fora de `sate_test_`. Use um projeto e volume de teste isolados. A suíte cria registros fictícios com identificadores próprios e somente exclui uma fixture de catálogo sem vínculos. Os volumes de teste podem ser preservados entre execuções.

[Modelo documental aprovado](diagramas/modelo-documental.md) · [Validação de infraestrutura da etapa 09](imagens/validacao-api-etapa09.md).

[Validação e captura do Swagger da etapa 10](imagens/validacao-api-etapa10.md).
