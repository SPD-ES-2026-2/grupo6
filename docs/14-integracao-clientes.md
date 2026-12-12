# Integração de clientes

O Desktop e a API usam os contratos do módulo integrador, com as dependências Camel excluídas das aplicações em execução. Cada aplicação mantém a responsabilidade sobre o próprio banco. O processo independente de integração recebe os eventos originais e executa as rotas Camel.

## Persistência e autoridade

Ao habilitar a integração no Desktop, o banco cria de forma aditiva as tabelas de outbox e réplica e os gatilhos de cliente. Os gatilhos registram inserção, atualização e tentativa de exclusão que efetivamente grava na origem. O evento e a operação de negócio participam da mesma transação SQLite. A aplicação mantém a outbox após o encerramento e reenvia os eventos pendentes. A revisão é crescente por identidade e a publicação não ultrapassa uma revisão ainda sem resultado. A fonte ORMLite e as operações JDBC usam a mesma exclusão mútua. O consumidor não acessa componentes JavaFX.

A API enfileira o cadastro junto ao cliente no mesmo documento, com origem, evento e instante. O MongoDB standalone aplica a criação de forma atômica por documento. A confirmação grava o resultado na pendência. Os metadados de réplica preservam a origem Desktop e a revisão, e as atualizações recebidas usam filtro condicional.

Os destinos confirmam após aplicar ou identificar que uma revisão já foi aplicada. Uma colisão de CPF com outro UUID é rejeitada. A réplica recebida no Desktop não gera um novo evento. A exclusão física de clientes no MongoDB permanece protegida devido aos vínculos entre coleções. A carga inicial enfileira clientes locais preexistentes sem metadados. A reconciliação periódica do estado completo continua pendente.

## Executar

Configure MongoDB e Redis locais de acordo com [o guia da API](08-guia-api-rest.md) e [o guia do integrador](13-integrador.md). Os três processos devem usar os mesmos valores de `SATE_REDIS_URI` e `SATE_REDIS_PREFIX`. Com os serviços saudáveis, compile e instale os módulos locais no Maven:

```powershell
mvn install -DskipTests
```

Use terminais separados na raiz do repositório:

```powershell
mvn -pl integrador exec:java
java -jar api-odm/target/sate-api-odm-0.1.0.jar
mvn -pl desktop-orm javafx:run
```

A API também exige `SATE_MONGODB_URI`. O Desktop usa o banco indicado por `sate.db.path`. Use dados fictícios e portas em loopback.

## Teste de ponta a ponta

Empacote o JAR da API e prepare Redis e MongoDB isolados. Informe `SATE_API_TEST_JAR` (caminho absoluto do JAR), `SATE_HTTP_TEST_BASE` (URL loopback com porta livre), `SATE_REDIS_TEST_URI` e `SATE_MONGODB_TEST_URI` (banco prefixado com `sate_test_`). Execute:

```powershell
mvn -pl api-odm -am package -DskipTests
mvn -pl desktop-orm -am -Pintegration-it verify
```

`ClientesEntreBancosIT` cria um arquivo SQLite temporário e inicia a API como processo separado. O cenário usa o serviço de clientes do Desktop e HTTP real, sem injetar diretamente os registros nos bancos. Ele insere um cliente antes de iniciar o Camel para verificar a retenção, consulta o UUID pela API, verifica a confirmação na outbox, insere outro cliente por HTTP e consulta o mesmo UUID pelo serviço Desktop. Ao reabrir o SQLite, os registros permanecem disponíveis. A validação utiliza a camada de serviços do Desktop, sem abrir a janela JavaFX.

## Expansão do cenário

A suíte também cadastra equipamentos nos dois sentidos, técnicos e serviços pelo Desktop, abre uma ordem por HTTP, executa o atendimento no serviço Desktop e consulta o agregado entregue na API. Os testes usam bancos e Redis isolados. Consulte o [roteiro de demonstração](16-demonstracao-integrada.md).
