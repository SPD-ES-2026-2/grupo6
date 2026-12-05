# Modelagem do SATE

A modelagem parte das sete entidades do domínio e distribui a persistência conforme as consultas e a responsabilidade de cada aplicação. Os diagramas descrevem o desenho acadêmico. A integração será implementada na segunda entrega.

## Diagrama de classes

![Diagrama de classes](diagramas/diagrama-classes.svg)

[Arquivo PlantUML](diagramas/diagrama-classes.puml). Diagnóstico e item são partes da ordem. A composição indica dependência de ciclo de vida, sem implicar exclusão automática do histórico. O item resolve o N:M com Serviço, que conserva existência independente. Os atributos de referência nas classes representam as associações desenhadas, sem vínculo persistente duplicado.

## Diagrama de componentes

![Diagrama de componentes](diagramas/diagrama-componentes.svg)

[Arquivo PlantUML](diagramas/diagrama-componentes.puml). Cada aplicação grava pelo serviço e pela persistência de seu próprio módulo. A região destacada reúne a integração futura. A referência docente publica operações em JSON e consome mensagens com Lettuce. Dela foi adotada a separação entre publicação, assinatura e processamento. [Tutorial do professor](https://github.com/marceloakira/tutorials/tree/main/integrador-redis)

## Sequência de inclusão ORM

![Sequência de cadastro do cliente](diagramas/sequencia-inclusao-orm.svg)

[Arquivo PlantUML](diagramas/sequencia-inclusao-orm.puml). A consulta pelo CPF ajuda a explicar uma duplicidade antes da inserção. A restrição única no banco também protege contra gravações concorrentes.

## Sequências de integração

![Sequências ORM para ODM e ODM para ORM](diagramas/sequencia-integracao.svg)

[Arquivo PlantUML](diagramas/sequencia-integracao.puml). O cenário A replica um cliente cadastrado no desktop. O cenário B replica uma solicitação aberta na API como ordem `ABERTA`. Os cenários pressupõem que as referências necessárias já existem no destino. Referências ausentes devem gerar falha registrável e reconciliação, sem criar cadastros incompletos.

| Campo do envelope | Semântica |
| --- | --- |
| `eventId` | UUID de uma operação publicada. Reutilizado quando a mesma operação é reapresentada. |
| `entityId` | UUID global da entidade. |
| `entityType` | Tipo de entidade conhecido pelo conversor. |
| `operation` | Inclusão, atualização ou exclusão autorizada. |
| `source` | Aplicação que confirmou a alteração local. |
| `occurredAt` | Instante UTC em ISO 8601. |
| `schemaVersion` | Versão do contrato de serialização. |
| `payload` | Campos de negócio estritamente necessários ao destino. |

### Responsabilidade de escrita

As duas aplicações podem iniciar o cadastro de clientes e equipamentos conforme RF01, RF02, RF13 e RF14. Após a integração, o sistema que originar um cadastro mantém a autoridade sobre aquele UUID e aplica as alterações permitidas. O outro sistema pode consultar a réplica. Quando uma operação permitida partir de uma réplica, a aplicação deve encaminhá-la à origem autorizada; o protocolo desse encaminhamento fica para a segunda entrega. CPFs iguais associados a UUIDs diferentes exigem reconciliação explícita, sem sobrescrita automática.

O desktop é a autoridade sobre técnicos e serviços. Ordens podem ser abertas pelos dois canais, com UUID gerado na origem. Para a ordem aberta na API, a API escreve os dados iniciais uma vez. A partir da criação, o desktop é a autoridade sobre a evolução do atendimento, incluindo técnico, diagnóstico, itens, valores e situação. A API recebe essas atualizações para consulta.

### Idempotência e falhas

A publicação ocorre depois de confirmar a persistência na origem. O processamento valida envelope e operações autorizadas, usa chaves únicas por UUID e aplica atualizações de forma idempotente. O registro de eventos processados, se adotado, deve ser acoplado atomicamente à gravação no destino ou exigir verificação do estado aplicado antes de reconhecer uma repetição. O caminho de aplicação de uma réplica suprime republicação. Logs de falha retêm identificadores e motivo, com exposição mínima de dados pessoais.

Redis Pub/Sub entrega no máximo uma vez e não mantém mensagens para consumidores desconectados. O sucesso de `PUBLISH` não comprova a gravação remota. Entre o commit e a publicação também há uma janela de perda. A entrega final deve avaliar reconciliação periódica a partir da autoridade por UUID e, se necessário, um registro durável de eventos na origem para detectar lacunas e reapresentá-las. Na reconciliação, o estado atual da autoridade prevalece sobre um evento atrasado. [Semântica de entrega do Redis Pub/Sub](https://redis.io/docs/latest/manual/pubsub/)

## Diagrama de estados

![Ciclo de vida da ordem de serviço](diagramas/diagrama-estados-os.svg)

[Arquivo PlantUML](diagramas/diagrama-estados-os.puml). Aprovar e iniciar a manutenção são tratados como uma operação de transição, sem introduzir um estado ou atributo novo de aprovação. A conclusão registra a data e exige que ela não anteceda a abertura. Somente os três estados anteriores à manutenção aceitam cancelamento. Ordens entregues e canceladas são terminais. O bloqueio dos itens na entrega respeita RN16.

## Modelo relacional SQLite

![Modelo relacional SQLite](diagramas/modelo-relacional.svg)

[Arquivo PlantUML](diagramas/modelo-relacional.puml). Chaves primárias usam UUID em TEXT canônico com `NOT NULL`. Chaves estrangeiras usam o mesmo tipo. O técnico e a data de conclusão são opcionais. O diagnóstico tem FK única para a ordem e o CPF normalizado tem restrição única. `numero_serie` permanece um atributo pesquisável sem pressupor unicidade global entre fabricantes.

| Tabela | Índices e restrições adicionais |
| --- | --- |
| `equipamento` | Índice em `cliente_id`. |
| `ordem_servico` | Índices `(equipamento_id, data_abertura)`, `(tecnico_id, data_abertura)` e `(status, data_abertura)`. CHECK do conjunto de estados, do valor total não negativo e da ordem cronológica quando a conclusão estiver presente. |
| `diagnostico` | A restrição UNIQUE em `ordem_servico_id` já cobre a busca por ordem. |
| `servico` | CHECK de `valor_base >= 0`. |
| `item_ordem_servico` | Índices em `ordem_servico_id` e `servico_id`. CHECK de quantidade positiva e valor unitário não negativo. |

Habilitar `PRAGMA foreign_keys = ON` em cada conexão, antes de transações, via configuração SQLite JDBC ou inicialização equivalente. Usar restrição de exclusão para vínculos que protegem histórico. Quantidade, centavos e epoch devem ser gravados como inteiros. Considerar tabelas STRICT ou CHECK de tipo para impedir coerções indevidas. A alteração de itens e total deve compartilhar uma transação. Regras de transição e validação monetária permanecem na camada de serviços. [Tipos SQLite](https://www.sqlite.org/datatype3.html) · [Chaves estrangeiras SQLite](https://www.sqlite.org/foreignkeys.html)

## Modelo documental

[Modelo documental MongoDB, exemplos e índices](diagramas/modelo-documental.md). A ordem é a unidade de leitura e atualização de diagnóstico e itens. Entidades independentes ficam em coleções próprias, referenciadas por UUID.

## Comparação entre ORM e ODM

| Critério | SQLite / ORMLite | MongoDB / Spring Data |
| --- | --- | --- |
| Diagnóstico 1:1 | FK única em tabela dependente | Campo de objeto opcional dentro da ordem |
| Serviços N:M | Tabela associativa com FKs | Itens incorporados com referência ao catálogo |
| Histórico | Junções e índices de chaves estrangeiras | Leitura conjunta do agregado e consultas por referências |
| Integridade | FKs, unicidade, CHECK e serviço | Índices únicos, atualização da ordem como unidade e verificações do serviço |

## Decisões arquiteturais

- **Identidade** — Gerar UUID na primeira gravação e reusar o mesmo identificador em toda réplica. Persistir como texto canônico tanto nas chaves SQLite quanto nas referências e `_id` do MongoDB.
- **Dinheiro** — Usar `BigDecimal` na aplicação e escala de dois decimais. No SQLite, converter em centavos exatos com `movePointRight(2).longValueExact()` e recuperar com `BigDecimal.valueOf(centavos, 2)`. Validar escala e intervalo antes de persistir. ORMLite pode mapear representação intermediária `long` ou um persister de tipo personalizado; o driver JDBC trabalha com o inteiro de 64 bits. Em MongoDB, mapear explicitamente Decimal128 e aplicar o mesmo limite de valores representáveis em centavos para permitir ida e volta. Valores históricos são copiados na inclusão do item.
- **Tempo** — Usar `Instant` em UTC, com precisão comum de milissegundos. SQLite armazena epoch em INTEGER convertido por `Instant.toEpochMilli()` e `Instant.ofEpochMilli()`. MongoDB usa BSON Date, e o envelope usa ISO 8601 em UTC. Truncar para milissegundos no limite da aplicação.
- **Implementação posterior** — Os conversores, as transações, os índices e a integridade serão verificados nas etapas de implementação, sem alterar os atributos de domínio desta etapa. [ORMLite JDBC](https://ormlite.com/javadoc/ormlite-jdbc/overview-summary.html) · [SQLite JDBC](https://github.com/xerial/sqlite-jdbc) · [Mapeamento Spring Data](https://docs.spring.io/spring-data/mongodb/reference/mongodb/mapping/mapping.html)

## Rastreabilidade

| Elemento | Requisitos | Regras |
| --- | --- | --- |
| Classes e modelos SQLite/MongoDB | RF01–RF20, RNF02–RNF03, RNF11 | RN01–RN14, RN18–RN19 |
| Componentes e cadastro ORM | RF01–RF20, RNF01–RNF04, RNF06–RNF07 | RN01–RN07, RN18 |
| Ciclo de vida e valores | RF05–RF12, RF15–RF20, RNF11 | RN08–RN17 |
| Integração | RF21–RF27, RNF05, RNF13–RNF14 | RN18–RN20 |
| Projeto e validação | RNF08–RNF10, RNF12 | Estratégias de teste, documentação e versionamento nas etapas correspondentes |

Consulte os [requisitos](requisitos.md), as [regras de negócio](regras-de-negocio.md) e o [backlog](03-divisao-tarefas.md).

## Geração dos diagramas

Use Java 21 e obtenha o PlantUML 1.2025.4 pelo [artefato oficial distribuído no Maven Central](https://repo.maven.apache.org/maven2/net/sourceforge/plantuml/plantuml/1.2025.4/). Guarde o JAR fora do repositório. Diagramas com layout de grafo declaram Smetana, que funciona no Java sem instalação externa de Graphviz. A partir da raiz, execute em PowerShell:

```powershell
$jar = 'C:\caminho\plantuml-1.2025.4.jar'
java -jar $jar -charset UTF-8 -tsvg -checkonly -failfast2 'docs/diagramas/*.puml'
java -jar $jar -charset UTF-8 -tsvg -failfast2 'docs/diagramas/*.puml'
```

Versione os fontes e os SVGs regenerados. [Layout Smetana](https://plantuml.com/layout-engines) · [Linha de comando PlantUML](https://plantuml.com/command-line)
