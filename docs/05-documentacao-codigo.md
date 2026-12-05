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

## Camada de serviços

O pacote `br.ufg.sate.desktop.service` recebe a mesma `ConnectionSource` por construtor e usa os DAOs existentes. `OrdemServicoService` também aceita um `Clock`, com UTC como padrão. A entidade mantém as invariantes. O serviço coordena o caso de uso, e o DAO consulta e persiste os dados.

| Serviço | Métodos relevantes |
| --- | --- |
| `ClienteService` | `cadastrar`, `atualizar`, `excluir`, `buscarPorId`, `buscarPorCpf`, `buscarPorNome`, `listar`. Normaliza o CPF e consulta existência. A unicidade do SQLite é a garantia definitiva. |
| `EquipamentoService` | CRUD, `listarPorCliente` e `buscarPorNumeroSerie`. Exige cliente existente e permite números de série repetidos. A transferência é permitida até a abertura da primeira ordem. Depois disso, a propriedade fica vinculada ao histórico. |
| `TecnicoService` | CRUD e buscas por nome e especialidade. Protege técnicos referenciados. |
| `ServicoService` | CRUD, busca por nome e atualização de descrição e valor-base. O valor unitário contratado permanece no item. |
| `OrdemServicoService` | Abertura, atribuição de técnico, diagnóstico, itens, orçamento, aprovação, conclusão, entrega, cancelamento, histórico por equipamento e filtros por cliente, equipamento, técnico e situação. |

Os cadastros geram UUID ou aceitam a identidade fornecida. A atualização preserva o UUID. Buscas individuais retornam `Optional` e listagens vazias retornam listas sem resultados. Buscas simples e listagens de equipamento ou ordem podem conter referências apenas com UUID. `buscarCompleta` carrega equipamento, cliente, técnico, diagnóstico, serviços e itens. `consultarValorTotal` retorna o total persistido, e `consultarItens` carrega a composição.

### Orçamento e ciclo de atendimento

O diagnóstico é opcional e único. Pode ser registrado após o início do diagnóstico ou ajustado enquanto a ordem aguarda aprovação. Um orçamento pode ter total zero ou composição vazia, conforme as cardinalidades aprovadas. A carga completa do DAO confere a soma dos itens. Os métodos de serviço nunca recebem um valor total para gravar.

`apresentarOrcamento` muda a ordem para `AGUARDANDO_APROVACAO` e retorna um `OrcamentoApresentado` imutável. `consultarOrcamento` recupera a versão vigente para reapresentação. O atendente chama `aprovarOrcamento` com o orçamento autorizado pelo cliente. Na mesma transação, o serviço compara diagnóstico, itens, quantidades, preços e total com o conteúdo persistido. Uma divergência exige reapresentação, mesmo quando o total não mudou. A aprovação inicia `EM_MANUTENCAO` e encerra a edição da composição no domínio e nos DAOs.

O avanço de estado representa a aprovação. O esquema atual não armazena identidade do aprovador nem trilha separada de auditoria. Conclusão registra a data e a compara com a abertura. Cancelamento é permitido até a manutenção e preserva o histórico.

### Transações e erros

Os DAOs compartilham uma fonte. O DAO de itens grava os itens e o total na mesma transação. As operações da ordem retornam a versão recarregada e lançam exceção se a transação falhar. Se o chamador agrupar várias operações, a confirmação final depende da transação externa.

`ServicoException` diferencia validação, registro ausente, duplicidade, regra de negócio e falha de persistência. A tradução usa códigos SQLite em vez de mensagens do driver. A interface apresenta a mensagem pública. A causa original fica disponível para diagnóstico e pode conter detalhes técnicos sensíveis. A futura publicação de eventos pode ser ligada à confirmação da transação externa após cadastros e mudanças de atendimento.

### Exemplo

```java
try (var banco = new DatabaseManager()) {
    var ordens = new OrdemServicoService(banco.connectionSource());
    var ordem = ordens.abrir(equipamentoId, "Aquecimento");
    ordens.atribuirTecnico(ordem.getId(), tecnicoId);
    ordens.iniciarDiagnostico(ordem.getId());
    ordens.registrarDiagnostico(ordem.getId(), "Falha no componente");
    ordens.adicionarServico(ordem.getId(), servicoId, 1);
    var apresentado = ordens.apresentarOrcamento(ordem.getId());
    // Após exibir o orçamento e obter a autorização do cliente:
    ordens.aprovarOrcamento(apresentado);
    ordens.concluirManutencao(ordem.getId());
    ordens.entregarEquipamento(ordem.getId());
}
```

### Rastreabilidade

| Requisitos | Implementação e regras de negócio |
| --- | --- |
| RF01–RF04 | Cadastros, consultas, atualizações e proteção de vínculos. RN01–RN02, RN06, RN09, RN11–RN12 e RN18–RN19. |
| RF05–RF07 | Abertura, técnico opcional e diagnóstico único. RN03–RN07 e RN19. |
| RF08–RF10 | Itens, preços e total, orçamento e estados do atendimento. RN08–RN17. |
| RF11–RF12 | Histórico do equipamento e filtros por cliente, técnico e situação. RN03–RN06 e RN18. |

RF01 a RF12 são atendidos pelos serviços Desktop e pela interface JavaFX. RF13 a RF20 são atendidos na API REST. RF21 a RF27 pertencem à etapa de integração.

## Interface desktop JavaFX

A aplicação usa JavaFX 21, FXML e a folha `css/sate.css`, com navegação azul-escura, conteúdo claro e etiquetas de situação. `SateApplication` abre um único `DatabaseManager`, monta `ServicosDesktop` e libera o banco no fechamento. `Navegacao` insere as telas FXML na janela principal e usa `FXMLLoader.controllerFactory` para injetar os serviços e o contexto de navegação nos controllers.

| Pacote | Responsabilidade |
| --- | --- |
| `br.ufg.sate.desktop.app` | Entrada JavaFX, serviços compartilhados e navegação. |
| `br.ufg.sate.desktop.controller` | Eventos das telas, seleção de registros, atualização dos controles e chamadas aos serviços. |
| `br.ufg.sate.desktop.view` | Projeção das listagens de ordens sem carregar relacionamentos recursivos. |
| `br.ufg.sate.desktop.util` | Formatos pt-BR, ações visuais por estado, tabelas, seletores e mensagens. |

Os FXMLs `main`, `dashboard`, `clientes`, `equipamentos`, `tecnicos`, `servicos`, `ordens-servico`, `detalhes-ordem-servico` e `historico` ficam em `desktop-orm/src/main/resources/fxml`. A janela tem tamanho inicial de 1220 × 790 e mínimo de 1024 × 700. Os formulários usam rolagem ou quebra de linha quando necessário. Estados, mensagens e datas são exibidos em português brasileiro. A interface formata e ordena moedas e instantes pelos tipos originais. A validação definitiva permanece no domínio e nos serviços.

As operações locais rodam de forma síncrona na JavaFX Application Thread, serializando o uso da conexão física. Ao salvar, a tela recarrega os registros relevantes. Essa solução mantém o fluxo simples e pode bloquear a interface em consultas grandes, especialmente no histórico que carrega a composição de cada ordem do equipamento selecionado. Mensagens de sucesso aparecem na própria tela, e alterações sensíveis ou falhas usam diálogos. O aplicativo reduz o logging de depuração da ORMLite e evita registrar argumentos de cadastro.

A aprovação mantém em memória o `OrcamentoApresentado` exibido. Alterações em diagnóstico ou itens invalidam essa cópia. Em conflito de aprovação, a tela recarrega a ordem e o serviço exige que a composição autorizada corresponda à vigente. A abertura com técnico opcional usa uma sobrecarga transacional do serviço para desfazer a inclusão se a atribuição falhar.

Execute `mvn -pl desktop-orm javafx:run` na raiz ou `mvn javafx:run` no módulo. O plugin JavaFX 0.0.8 usa `SateApplication` como classe principal. O JAR Maven contém código e recursos, enquanto o plugin fornece o runtime JavaFX. Consulte o [guia do usuário](07-guia-usuario-desktop.md) para isolar o banco da demonstração.

## Próximas etapas

## API Spring Boot

A classe SateApiApplication inicializa o módulo API independente do Desktop. OpenApiConfiguration configura os metadados da documentação, StatusController informa a identidade da API e MongoPingHealthIndicator executa um ping ao MongoDB para compor a saúde do Actuator. A API escuta em loopback e recebe a URI por variável de ambiente. O [guia da API](08-guia-api-rest.md) detalha a execução, os endpoints e as representações documentais previstas.

### Organização do ODM

Os cinco documentos principais usam `@MongoId(FieldType.STRING)` e referências UUID em texto. `OrdemServicoDocument` incorpora `DiagnosticoEmbedded` e `ItemOrdemServicoEmbedded`, com nomes de campos compatíveis com o Extended JSON. A configuração do conversor omite o discriminador `_class` porque as coleções e os campos incorporados usam tipos concretos.

Cinco interfaces `MongoRepository` fazem persistência e consultas derivadas. `OrdemServicoConsultas` combina critérios tipados e ordena por abertura decrescente e UUID ascendente. `ClienteService`, `EquipamentoService`, `OrdemServicoService` e `CatalogoService` cuidam das referências e dos casos de uso. `ApiMapper` projeta os documentos em DTOs. Os controllers cuidam do HTTP e `ApiExceptionHandler` padroniza erros com Problem Details.

O SQLite usa chaves estrangeiras e múltiplas tabelas para carregar a composição. O MongoDB usa referências textuais a cadastros e grava diagnóstico, itens e total juntos no documento de ordem. As verificações de relacionamento no serviço não equivalem a chaves estrangeiras nem a transações entre coleções. Consulte a [autoridade de escrita e o mapa de requisitos](08-guia-api-rest.md#endpoints-de-negócio).

## Verificação e cobertura

O POM pai oferece o perfil `coverage` para instrumentar a suíte padrão. Com `mongo-it`, o Failsafe acrescenta a atividade dos testes MongoDB ao relatório da API na mesma execução. Consulte a [matriz de rastreabilidade](09-matriz-rastreabilidade.md) e o [relatório de qualidade](10-relatorio-qualidade.md).

## Gerar JavaDoc

Na raiz, execute `mvn javadoc:javadoc` com Java 21. Com a execução validada do plugin Maven Javadoc 3.12.0, abra `target/reports/apidocs/index.html` em cada módulo. A geração terminou com sucesso nos dois módulos. Permanecem avisos de membros públicos sem comentário ou sem tags completas. A documentação gerada fica em `target`.
