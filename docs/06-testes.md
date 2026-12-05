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

## Resultado da etapa 08

O Surefire preservou os 57 testes anteriores e passou a executar 62 testes por comando Maven. Os cinco novos testes verificam formatação monetária, conversão estrita, data, rótulos e ações por estado, além do rollback na abertura com técnico inválido.

| Categoria | Executados | Falhas | Erros | Ignorados |
| --- | ---: | ---: | ---: | ---: |
| Unitários de domínio, conversores e mapeamento | 25 | 0 | 0 | 0 |
| Integração da persistência SQLite | 20 | 0 | 0 | 0 |
| Unitários de serviços | 4 | 0 | 0 | 0 |
| Integração de serviços, incluindo abertura pelo Desktop | 9 | 0 | 0 | 0 |
| Unitários de apresentação | 4 | 0 | 0 | 0 |
| **Total por execução** | **62** | **0** | **0** | **0** |

`mvn clean test`, `mvn -pl desktop-orm -am clean test` e `mvn clean package` passaram com Java 21. A aplicação foi iniciada com `mvn -pl desktop-orm "-Dsate.db.path=$db" javafx:run` em um arquivo temporário. A inspeção direta conferiu a janela, o painel vazio, o menu lateral e a navegação até Clientes.

### Verificação gráfica separada

`VerificacaoGrafica` é um roteiro optativo executado fora do Surefire. Em janela real, ele aciona os controles JavaFX e abre todos os FXMLs. Conferiu validação do cadastro vazio, persistência de cliente, equipamento, técnico e dois serviços, abertura e atribuição, diagnóstico, composição, divergência do orçamento após edição, confirmação de aprovação, conclusão, entrega e consulta no histórico em modo de leitura. Após fechar e reabrir a aplicação no mesmo arquivo temporário, verificou estado Entregue, diagnóstico, data de conclusão e total de R$ 101,00. As [dez capturas](07-guia-usuario-desktop.md#recursos-e-registros-de-verificação) foram obtidas nesse roteiro gráfico. O roteiro automatizado complementa a inspeção manual, que se limitou à inicialização e à navegação até Clientes.

Para repetir a verificação gráfica no Windows, execute na raiz em uma sessão com desktop disponível:

```powershell
$dir = Join-Path $env:TEMP ("sate-grafico-" + [Guid]::NewGuid())
New-Item -ItemType Directory -Path $dir | Out-Null
mvn -pl desktop-orm test-compile dependency:build-classpath "-Dmdep.outputFile=$dir\classpath.txt"
if ($LASTEXITCODE) { throw "Falha na preparação do classpath." }
$deps = (Get-Content "$dir\classpath.txt" -Raw).Trim() -split ';'
$mods = ($deps | Where-Object { $_ -match '[\\/]org[\\/]openjfx[\\/].*-win\.jar$' }) -join ';'
$cp = ($deps | Where-Object { $_ -notmatch '[\\/]org[\\/]openjfx[\\/]' }) -join ';'
java --module-path $mods --add-modules javafx.controls,javafx.fxml  `
  -cp "desktop-orm/target/classes;desktop-orm/target/test-classes;$cp" `
  br.ufg.sate.desktop.app.VerificacaoGrafica "$dir\demo.db" "$dir\capturas"
```

O roteiro só aceita um caminho de banco que ainda não exista. As capturas permanecem na pasta indicada.

## Etapa 09 — API e MongoDB

Os testes unitários do indicador cobrem sucesso e indisponibilidade. Os testes de contexto usam MockMvc e simulam o MongoTemplate para validar JSON, HTTP, OpenAPI, Swagger UI e ocultação da configuração. O Failsafe executa a integração optativa com ping autenticado e Actuator no MongoDB isolado. O [guia da API](08-guia-api-rest.md) reproduz a configuração e os comandos.

| Comando | Desktop | Unitários da API | Contexto HTTP | MongoDB real | Total aprovado |
| --- | ---: | ---: | ---: | ---: | ---: |
| `mvn clean test` | 62 | 2 | 4 | 0 | 68 |
| `mvn -pl api-odm -am clean test` | 0 | 2 | 4 | 0 | 6 |
| `mvn clean package` | 62 | 2 | 4 | 0 | 68 |
| `mvn -pl api-odm -am -Pmongo-it verify` | 0 | 2 | 4 | 1 | 7 |

Zero falhas, erros ou ignorados em cada execução bem-sucedida. São 69 testes distintos. A [validação HTTP](imagens/validacao-api-etapa09.md) inclui a transição de saúde com uma parada real do MongoDB.

## Etapa 10 — ODM e endpoints REST

Os testes unitários cobrem CPF, UUID, dinheiro, precisão temporal, consistência de composição, mapeamento e referências. Os testes HTTP de contexto e MockMvc verificam contratos, Location, validação, métodos permitidos e erros. O perfil `mongo-it` valida autenticação, BSON, chaves de índice, unicidade, consultas, atualização e exclusão de fixture sem vínculos e preservação do documento após rejeição. Os testes de ponta a ponta usam HTTP em porta aleatória contra MongoDB real, incluindo a leitura de ordens completas inseridas por fixtures.

| Comando | Desktop | Unitários API | HTTP sem MongoDB | MongoDB | Ponta a ponta | Aprovados |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `mvn clean test` | 62 | 11 | 11 | 0 | 0 | 84 |
| `mvn -pl api-odm -am clean test` | 0 | 11 | 11 | 0 | 0 | 22 |
| `mvn clean package` | 62 | 11 | 11 | 0 | 0 | 84 |
| `mvn -pl api-odm -am -Pmongo-it verify` | 0 | 11 | 11 | 5 | 3 | 30 |
| `mvn -Pmongo-it verify` | 62 | 11 | 11 | 5 | 3 | 92 |

Surefire e Failsafe registraram zero falhas, erros ou ignorados. Há 92 testes distintos, incluindo os 69 existentes. A verificação do JAR e as evidências HTTP estão no [registro da etapa 10](imagens/validacao-api-etapa10.md).

## Etapa 11 — Consolidação

A suíte padrão aprova 87 casos e a completa aprova 97, com cinco novos desde a etapa 10. O [inventário e o relatório](10-relatorio-qualidade.md) discriminam classes, cobertura JaCoCo e regressões. A [matriz](09-matriz-rastreabilidade.md) indica o que cada evidência verifica. O roteiro JavaFX continua optativo e separado do total JUnit.

Para cobertura por módulo, execute `mvn -Pcoverage clean verify`. Com a base de teste isolada, execute `mvn '-Pcoverage,mongo-it' clean verify`. Os relatórios ficam em `target/site/jacoco/` nos dois módulos.
