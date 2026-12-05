# Roteiro de demonstração do SATE

**Duração sugerida** — 10 a 15 minutos, ajustável à orientação do professor. Use dados fictícios. Prepare Java 21, Maven e Docker Compose e valide a configuração antes da apresentação.

## 1. Projeto e arquitetura — 1 min

Apresente o problema do histórico disperso e o objetivo de demonstrar dois modelos de persistência. Mostre o [diagrama de componentes](diagramas/diagrama-componentes.svg) e identifique Desktop JavaFX/ORMLite/SQLite, REST Spring Boot/MongoDB e a integração planejada.

## 2. Desktop ORM — 4 min

```powershell
$db = Join-Path $env:TEMP ("sate-demo-" + [Guid]::NewGuid() + ".db")
mvn -pl desktop-orm "-Dsate.db.path=$db" javafx:run
```

1. Cadastre **Cliente Demonstração**, CPF textual fictício `001.234.567-89`, telefone fictício e e-mail `demo@example.test`. Cadastre um notebook associado, um técnico e dois serviços.
2. Abra a ordem para o notebook, associe o técnico e clique em **Iniciar diagnóstico**. Registre o diagnóstico e adicione um reparo de R$ 80,00 e duas unidades de limpeza de R$ 10,50.
3. Apresente o orçamento de R$ 101,00 e registre a aprovação. Conclua a manutenção, registre a entrega e consulte a ordem no histórico.
4. Se houver tempo, reabra o Desktop usando a mesma variável `$db` e recupere os dados. [Guia e capturas do Desktop](07-guia-usuario-desktop.md).

## 3. SQLite — 1 min

Mostre as sete tabelas no [modelo relacional](diagramas/modelo-relacional.svg). Explique que diagnóstico e item referenciam a ordem, que o item liga ordem e catálogo e que o preço histórico é distinto do catálogo vigente. Mostre UUID textual e R$ 101,00 em 10.100 centavos. O teste `EsquemaSqliteTest` verifica tipos físicos, chaves estrangeiras e restrições.

## 4. REST ODM — 3 min

Configure `.env` e `SATE_MONGODB_URI` conforme o [guia da API](08-guia-api-rest.md#executar-em-desenvolvimento), sem projetar credenciais. Em um terminal na raiz, execute:

```powershell
docker compose up -d --wait mongodb
mvn -pl api-odm spring-boot:run
```

Abra `http://127.0.0.1:8080/swagger-ui/index.html`. Execute, em sequência, cadastro de cliente, cadastro do equipamento vinculado e abertura da ordem com problema fictício. Mostre HTTP 201 e `Location`, consulte a ordem pelo UUID, situação ABERTA, valor inicial zero e histórico. Use os corpos e URLs do [arquivo HTTP](exemplos-api.http). Diagnóstico e orçamento da ordem nova retornam 204.

## 5. MongoDB — 2 min

Mostre as cinco coleções e a ordem com diagnóstico e lista de itens incorporados. A inspeção registrada demonstra UUID em BSON String, valores Decimal128, instantes BSON Date e situação textual. Para ilustrar uma ordem concluída, use a fixture isolada do `FluxoHttpIT` e as [respostas registradas](imagens/validacao-api-etapa10.md). Identifique a fixture como dado fictício inserido pelo teste, sem comunicação com o Desktop.

## 6. Qualidade — 2 min

Mostre a [matriz de rastreabilidade](09-matriz-rastreabilidade.md), os [resultados JUnit e JaCoCo](10-relatorio-qualidade.md) e a [CI](https://github.com/SPD-ES-2026-2/grupo6/actions/workflows/ci.yml). Se o tempo permitir, rode a suíte padrão ou mostre os relatórios gerados antes da apresentação.

```powershell
mvn clean test
mvn -Pmongo-it clean verify
mvn '-Pcoverage,mongo-it' clean verify
```

Os dois últimos comandos exigem a base de teste isolada configurada no guia. Ao encerrar, finalize a API com Ctrl+C e execute `docker compose stop mongodb`.

## 7. Próxima entrega — 1 min

Apresente o plano de integrar os bancos por Redis Pub/Sub e Lettuce, preservar UUIDs e valores históricos, tratar duplicidades e reconciliar divergências. A sincronização está reservada à segunda entrega.
