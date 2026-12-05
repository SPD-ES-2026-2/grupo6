# Documentação de código

## Compilação e verificação

Com JDK 21 e Maven 3.9.x, execute na raiz:

```powershell
mvn clean test
mvn -pl desktop-orm -am clean test
mvn clean package
```

Os testes unitários e de integração SQLite são executados pelo Surefire. Os JARs gerados são artefatos Maven comuns. As aplicações ainda não possuem classes de entrada.

## Pacotes do Desktop

| Pacote | Conteúdo |
| --- | --- |
| `br.ufg.sate.desktop.model` | As sete entidades ORM, identidade compartilhada e `StatusOrdemServico` |
| `br.ufg.sate.desktop.persistence` | `DatabaseManager`, inicialização do esquema e operações transacionais |
| `br.ufg.sate.desktop.persistence.converter` | `CentavosPersister` e `InstantMillisPersister` |
| `br.ufg.sate.desktop.dao` | DAOs de `Cliente`, `Equipamento`, `Tecnico`, `Servico`, `OrdemServico`, `Diagnostico` e `ItemOrdemServico` |

## Conexão e ciclo de vida

`DatabaseManager` abre uma conexão física por instância e fornece um `JdbcSingleConnectionSource` aos DAOs. O caminho padrão é `data/sate.db`, relativo ao diretório de execução. A propriedade JVM `-Dsate.db.path=outro/diretorio/sate.db` ou o construtor com `Path` seleciona outro arquivo. Os diretórios pais são criados quando faltam. O gerenciador deve ser usado com `try-with-resources`, pois é responsável pelo fechamento físico e pelo descarte do cache de DAOs da fonte.

A conexão usa `SQLiteConfig.enforceForeignKeys(true)`. O gerenciador verifica que `PRAGMA foreign_keys` retorna 1 antes de inicializar o esquema. O `busy_timeout` é de 5.000 ms, e transações usam `IMMEDIATE` para obter a reserva de escrita antes de ler e alterar dados da operação. O modo de journal definido no arquivo é preservado. A sincronização dos DAOs e transações é por fonte, sem conexão global ou pool. Instâncias distintas são independentes e podem apontar para arquivos de teste isolados.

## Esquema SQLite v1

O único mecanismo de criação é [schema.sql](../desktop-orm/src/main/resources/db/schema.sql). A inicialização usa transação e `PRAGMA user_version`. Um arquivo vazio na versão zero recebe o esquema e é marcado como versão 1 após a criação. Na reabertura, as definições das tabelas e índices esperados são comparadas às do recurso, tolerando diferenças de espaços. Um banco sem versão com objetos existentes, uma versão desconhecida ou uma definição v1 incompatível gera `SQLException` e permanece preservado. A inicialização não recria objetos removidos nem executa migrações automáticas.

| Tabela | Restrições e índices |
| --- | --- |
| Todas | Tabelas `STRICT`, UUID canônico em TEXT como chave primária e nulabilidade conforme o modelo. FKs usam `ON DELETE RESTRICT`. |
| `cliente` | CPF como texto de onze dígitos, único. |
| `equipamento` | FK obrigatória de cliente, com índice nessa coluna. Número de série aceita repetições de catálogo. |
| `tecnico` | Campos cadastrais obrigatórios. |
| `servico` | Valor base inteiro, não negativo. |
| `ordem_servico` | Equipamento obrigatório, técnico opcional, enum textual validado e total não negativo. A conclusão é obrigatória para ordens concluídas ou entregues e deve ser igual ou posterior à abertura. Índices compostos por equipamento, técnico ou estado, seguidos da abertura. |
| `diagnostico` | FK obrigatória e única para a ordem, com instante obrigatório. |
| `item_ordem_servico` | FKs obrigatórias para ordem e serviço, com índice em cada vínculo. Quantidade positiva dentro da faixa de `int` e valor unitário inteiro não negativo. |

O UUID e o enum usam `DataType.UUID` e `DataType.ENUM_STRING` nativos. O dinheiro usa `BigDecimal` no domínio e centavos inteiros no SQLite. O conversor rejeita valores negativos, frações de centavo e valores maiores que 92.233.720.368.547.758,07. Instantes são armazenados como milissegundos de época em `INTEGER`, com SQL NULL distinto de epoch zero.

## DAOs e consultas

As consultas individuais retornam `Optional`. Listagens sem correspondência retornam lista vazia. Inserir preserva o UUID. Atualizar e excluir retornam `true` quando alteram um registro e `false` para UUID ausente na tabela. Argumentos como UUID nulo e texto em branco são rejeitados antes do SQL. Violações de unicidade ou integridade propagam `SQLException` com a causa do driver. Chamadores podem distinguir os códigos de `SQLiteException` na cadeia de causas, evitando registrar mensagens com dados pessoais.

| DAO | Consultas específicas |
| --- | --- |
| Cliente | CPF normalizado com ou sem máscara e nome exato. |
| Equipamento | UUID do cliente e número de série exato, com todos os resultados. |
| Técnico | Nome e especialidade exatos. |
| Serviço | Nome exato. |
| Ordem | Equipamento, cliente, técnico e estado. O histórico por equipamento inclui todos os estados. |
| Diagnóstico | UUID da ordem, com resultado único opcional. |
| Item | UUID da ordem e UUID do serviço. |

As comparações textuais são sensíveis a maiúsculas, minúsculas e acentos, com espaços externos removidos nas entradas de consulta. As cláusulas usam parâmetros ORMLite. Consultas comuns ordenam por UUID crescente. Filtros de ordem e histórico ordenam por abertura decrescente, com desempate por UUID.

### Composição e integridade de atualização

`buscarPorId` e as listagens de ordem retornam dados básicos. As referências estrangeiras podem conter apenas o UUID. `buscarCompleta` carrega equipamento, cliente, técnico opcional, diagnóstico e itens em uma transação. Cada serviço distinto é recuperado uma vez por ordem. O método reutiliza o UUID de cada registro, preserva o valor unitário do item e entrega a composição à entidade por `carregarComposicao`, que verifica o total persistido.

O DAO de ordem insere a ordem aberta com total zero antes da inclusão dos itens. A atualização de ordem preserva os dados de abertura e o total calculado, valida a transição em relação ao estado persistido e mantém a data de conclusão registrada. A exclusão é limitada a ordens abertas que não possuam vínculos impeditivos. Os DAOs de itens e diagnósticos verificam o estado persistido antes de editar a composição. Os itens preservam ordem, serviço e preço histórico ao atualizar. Inserir, atualizar ou excluir item recalcula o total na mesma transação. Após modificar itens por DAO, recarregue a ordem para obter o total atualizado em memória.

### Exemplo de uso

```java
try (var banco = new DatabaseManager()) {
    var clientes = new ClienteDao(banco.connectionSource());
    var equipamentos = new EquipamentoDao(banco.connectionSource());

    banco.emTransacao(() -> {
        var cliente = new Cliente("Cliente Exemplo", "00123456789", "001", "cliente@example.test");
        clientes.inserir(cliente);
        equipamentos.inserir(new Equipamento("Notebook", "Exemplo", "Modelo A", "DEMO-001", cliente));
        return null;
    });
}
```

`emTransacao` usa o `TransactionManager` da ORMLite na mesma fonte de todas as operações. Uma falha que escapa do bloco cancela a unidade de trabalho e mantém a causa. Uma falha de uma operação aninhada pode ser tratada dentro da transação externa depois de desfazer aquela operação. Para regras que coordenam mais de um DAO, delimite a unidade completa no serviço.

## Próximas etapas

A camada de serviços coordenará os casos de uso, incluindo autorização e aprovação do orçamento, tratamento de erros para apresentação e concorrência entre diferentes sessões de usuário. As etapas seguintes configurarão a execução JavaFX e Spring Boot, além de adicionar JavaDoc de uso e exemplos HTTP. A integração entre aplicações permanece reservada para a segunda entrega.

Referências. [Manual ORMLite 6.1](https://ormlite.com/javadoc/ormlite-core/doc-files/ormlite.html) · [SQLite STRICT](https://www.sqlite.org/stricttables.html) · [Chaves estrangeiras SQLite](https://www.sqlite.org/foreignkeys.html)
