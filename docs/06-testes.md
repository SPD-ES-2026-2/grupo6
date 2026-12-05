# Testes

## Resultado da etapa 06

Os testes JUnit 5 rodam no Maven Surefire. A etapa preserva os 25 unitários já existentes e acrescenta 20 testes de integração SQLite. Os testes de integração usam `@TempDir`, arquivos isolados, JDBC e ORMLite reais. Fecham os recursos antes de remover o arquivo e não usam o banco de desenvolvimento.

| Classe | Tipo | Executados | Falhas | Erros | Ignorados |
| --- | --- | ---: | ---: | ---: | ---: |
| `ClienteTest` | Unitário | 4 | 0 | 0 | 0 |
| `DiagnosticoTest` | Unitário | 2 | 0 | 0 | 0 |
| `EquipamentoTest` | Unitário | 2 | 0 | 0 | 0 |
| `ItemOrdemServicoTest` | Unitário | 2 | 0 | 0 | 0 |
| `MapeamentoOrmTest` | Unitário | 3 | 0 | 0 | 0 |
| `OrdemServicoTest` | Unitário | 7 | 0 | 0 | 0 |
| `ServicoTest` | Unitário | 2 | 0 | 0 | 0 |
| `ConversoresTest` | Unitário | 3 | 0 | 0 | 0 |
| `DatabaseManagerTest` | Integração | 4 | 0 | 0 | 0 |
| `DaoSqliteTest` | Integração | 10 | 0 | 0 | 0 |
| `EsquemaSqliteTest` | Integração | 6 | 0 | 0 | 0 |
| **Total** | | **45** | **0** | **0** | **0** |

`mvn clean test`, `mvn -pl desktop-orm -am clean test` e `mvn clean package` passaram com Java 21. Os 45 testes passaram em cada execução. A API ODM ainda não possui testes de aplicação. JavaFX, MongoDB e Redis não são inicializados pelas suítes.

## Evidências

- **Infraestrutura** — Criação e reabertura de arquivo, sete tabelas, verificação de `foreign_keys` na conexão gerenciada, fechamento real, descarte do cache ORMLite, isolamento e preservação de esquemas incompatíveis.
- **CRUD e consultas** — Operações dos DAOs, consultas com parâmetros, correspondência exata, ordenação de histórico, casos ausentes e carga completa da ordem.
- **Integridade** — Rejeições por UUID ou CPF duplicado, diagnóstico repetido, referências inexistentes e exclusão de registros ainda referenciados. Comandos SQL diretos também verificam nulabilidade, UUID canônico, tipo estrito, quantidade, dinheiro, estado e data.
- **Conversão física** — O SQLite reportou `text` para UUID e estado e `integer` para dinheiro e data preenchida. Os sete estados foram gravados e lidos. O teste distinguiu SQL NULL de epoch zero e recuperou o limite de `INTEGER` para centavos sem perda.
- **Atomicidade** — Testes verificaram commit, rollback entre DAOs, falha aninhada tratada, falha inesperada com preservação da causa e rejeição de item que deixaria o total fora do intervalo. Também verificaram a proteção da composição de ordens encerradas.

## Resultado da etapa 07

Os 45 testes anteriores foram preservados. A etapa 07 acrescentou quatro testes unitários de tradução de erros e oito testes de integração dos serviços em arquivos SQLite temporários. O relógio fixo torna as datas reproduzíveis. As suítes não iniciam JavaFX, MongoDB ou Redis.

| Categoria | Executados | Aprovados | Falhas | Erros | Ignorados |
| --- | ---: | ---: | ---: | ---: | ---: |
| Unitários de domínio, conversores e mapeamento | 25 | 25 | 0 | 0 | 0 |
| Integração da persistência SQLite | 20 | 20 | 0 | 0 | 0 |
| Unitários de serviços (`OperacoesTest`) | 4 | 4 | 0 | 0 | 0 |
| Integração de serviços (`AtendimentoServiceTest`) | 8 | 8 | 0 | 0 | 0 |
| **Total por execução** | **57** | **57** | **0** | **0** | **0** |

`mvn clean test`, `mvn -pl desktop-orm -am clean test` e `mvn clean package` passaram com Java 21. O cenário completo chegou a `ENTREGUE`. Após reabrir o banco, o teste confirmou UUID, associações, diagnóstico, dois itens, preço histórico, total de R$ 101,00, data de conclusão e presença no histórico. Os demais testes cobrem duplicidades, exclusões impedidas, cancelamento, tentativas de saltos de estado, bloqueio após aprovação, orçamento desatualizado mesmo com total igual, data inválida e rollback de diagnóstico, itens e situação.

Nas etapas seguintes, validar interface, persistência MongoDB, contratos REST e sincronização entre os ambientes.
