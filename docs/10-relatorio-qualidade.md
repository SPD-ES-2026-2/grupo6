# Relatório de qualidade da primeira entrega

## Escopo, ambiente e estratégia

A revisão verifica RF01 a RF20, regras de domínio, persistência e contratos. A referência tinha 92 casos JUnit. A versão final tem 97. Os cinco novos casos se concentram em limites ODM, ordenação, compatibilidade OpenAPI e isolamento da base de testes. Os 92 anteriores foram preservados, sem mudanças nas regras de domínio.

Validação local em Windows, Java Temurin 21.0.13.1, Maven 3.9.16, SQLite via JDBC, Docker Engine 29.8.2, Compose 5.5.1 e MongoDB 8.0.38. O Surefire roda sem servidor de banco. Os testes Desktop de integração abrem arquivos SQLite temporários. O Failsafe usa `mongo-it`, banco com prefixo `sate_test_` e conta restrita. Os testes HTTP usam MockMvc ou servidor real em porta aleatória conforme a categoria.

## Inventário

D significa `mvn -pl desktop-orm -am test`. A significa `mvn -pl api-odm -am test`. M significa `mvn -pl api-odm -am -Pmongo-it verify`, com a base configurada pelo [guia da API](08-guia-api-rest.md#testes). G é o [roteiro gráfico optativo](06-testes.md#verificação-gráfica-separada), executado fora do Surefire. As referências na matriz apontam para as classes listadas aqui.

| Módulo | Classe | Categoria e responsabilidade | Casos | Requisitos | Regras verificadas | Infraestrutura | Comando |
| --- | --- | --- | ---: | --- | --- | --- | --- |
| Desktop | `ClienteTest` | Domínio, identidade e CPF | 4 | RF01 | RN19 | Nenhum serviço externo | D |
| Desktop | `DiagnosticoTest` | Domínio, diagnóstico único e obrigatório | 2 | RF07 | RN07 | Nenhum serviço externo | D |
| Desktop | `EquipamentoTest` | Domínio, proprietário obrigatório | 2 | RF02 | RN02 | Nenhum serviço externo | D |
| Desktop | `ItemOrdemServicoTest` | Domínio, preço histórico e quantidade | 2 | RF08–RF09 | RN10–RN13 | Nenhum serviço externo | D |
| Desktop | `OrdemServicoTest` | Domínio, composição, datas e estados | 7 | RF05–RF10 | RN04–RN05, RN08, RN10, RN14–RN17 | Nenhum serviço externo | D |
| Desktop | `ServicoTest` | Domínio, precisão do preço | 2 | RF04 | RN12 | Nenhum serviço externo | D |
| Desktop | `MapeamentoOrmTest` | Metadados ORMLite dos sete modelos | 3 | RNF02 | RN01–RN07, RN19 | Nenhum serviço externo | D |
| Desktop | `ConversoresTest` | Conversores de UUID, dinheiro e instante | 3 | RNF02, RNF11 | RN12, RN14, RN19 | Nenhum serviço externo | D |
| Desktop | `DaoSqliteTest` | Integração SQLite, CRUD, consultas, transações e vínculos | 10 | RF01–RF12 | RN01–RN11, RN16, RN18 | SQLite temporário (JDBC) | D |
| Desktop | `DatabaseManagerTest` | Integração SQLite, esquema, segurança de abertura e fechamento | 4 | RNF02 | RN18 | SQLite temporário (JDBC) | D |
| Desktop | `EsquemaSqliteTest` | Integração SQLite, tipos físicos, restrições, estados e rollback | 6 | RF05, RF08–RF10, RNF02 | RN02, RN04, RN10, RN12–RN14, RN19 | SQLite temporário (JDBC) | D |
| Desktop | `AberturaDesktopTest` | Serviço com SQLite, abertura e rollback da atribuição | 1 | RF05–RF06 | RN04–RN05 | SQLite temporário (JDBC) | D |
| Desktop | `AtendimentoServiceTest` | Serviços com SQLite, ciclo completo, integridade e aprovação | 8 | RF01–RF12 | RN01–RN18 | SQLite temporário (JDBC) | D |
| Desktop | `OperacoesTest` | Serviço unitário, tradução de exceções SQL | 4 | RNF11 | RN18 | Nenhum serviço externo | D |
| Desktop | `ApresentacaoTest` | Apresentação sem janela, moeda, datas e ações por estado | 4 | RF09–RF11, RNF01 | RN10, RN12, RN14–RN17 | Nenhum serviço externo | D |
| Desktop | `VerificacaoGrafica` | Roteiro JavaFX, 10 capturas, SQLite temporário | — | RF01–RF11, RNF01, RNF06 | RN01–RN18 | Janela JavaFX e SQLite temporário | G |
| API | `DocumentosTest` | Domínio ODM e projeção de preço histórico | 6 | RF13, RF15, RF18–RF19 | RN10–RN14, RN19 | Nenhum serviço externo | A |
| API | `CasosDeUsoTest` | Serviços unitários, validação de referências e abertura | 3 | RF14–RF15 | RN02, RN04–RN05 | Nenhum serviço externo | A |
| API | `MongoPingHealthIndicatorTest` | Unitário, saúde sem detalhes internos | 2 | RNF04, RNF14 | — | Nenhum serviço externo | A |
| API | `IsolamentoMongoTest` | Unitário, seleção efetiva da base de integração | 2 | RNF08, RNF14 | — | Nenhum serviço externo | A |
| API | `ApiContextTest` | HTTP com mocks, infraestrutura e especificação OpenAPI | 5 | RF13, RF16, RF19, RNF04 | RN18 | Nenhum serviço externo | A |
| API | `ContratosRestTest` | HTTP com mocks, códigos, Location, validação e erros | 7 | RF13–RF19, RNF04 | RN04, RN07–RN08, RN18 | Nenhum serviço externo | A |
| API | `MongoConnectivityIT` | Integração MongoDB, ping autenticado e health | 1 | RNF03, RNF08 | — | MongoDB isolado | M |
| API | `PersistenciaDocumentalIT` | Integração MongoDB, BSON, índices, relações e ordenação | 6 | RF13–RF20, RNF03 | RN01–RN14, RN19 | MongoDB isolado | M |
| API | `FluxoHttpIT` | Ponta a ponta em porta real, MongoDB isolado | 3 | RF13–RF20 | RN01–RN05, RN07–RN11, RN18 | MongoDB isolado | M |

## ORM e serviços

A suíte SQLite verifica inicialização e recusa de esquemas adulterados, chaves estrangeiras, restrições NOT NULL, UNIQUE e CHECK, consultas, ordenação, carga da composição, bloqueios de exclusão e reabertura. O DAO mantém itens e total na mesma transação. Os testes incluem rollback parcial com transação aninhada e reversão diante de erros de referência ou estouro monetário.

A camada de serviços verifica abertura com técnico opcional, diagnóstico único, aprovação vinculada à composição apresentada, recusa de aprovação desatualizada, bloqueio de itens após aprovação e estado terminal cancelado. Entrega e consulta do histórico foram repetidas também na interface.

## ODM, HTTP e ponta a ponta

A suíte MongoDB confirma os documentos das cinco coleções, diagnóstico e itens incorporados, tipos BSON, índices reais, CPF único, colisão de UUID, ordenação e interseção de filtros. A atualização da composição ocorre em um único documento. A consistência entre coleções depende das verificações dos serviços. O Compose usa uma instância standalone.

Os testes HTTP verificam métodos e Location, códigos 200, 201, 204, 400, 404, 405, 409 e 503, erros padronizados, DTOs, corpo malformado, validação de referências e autoridade de escrita. A leitura de diagnóstico ausente é distinta de ordem inexistente. A especificação OpenAPI inclui os códigos e métodos exercitados pelos testes. A suíte de ponta a ponta usa servidor HTTP real, MongoDB e fixtures de ordens completas.

## Matriz de requisitos

A [matriz de rastreabilidade](09-matriz-rastreabilidade.md) analisa individualmente 27 requisitos funcionais, 14 não funcionais e 20 regras. RF01 a RF20 têm evidências nesta entrega. A usabilidade e a privacidade têm validação parcial, e a preservação de identidade entre sistemas ainda depende da integração.

## Compatibilidade semântica

| Conceito | SQLite | MongoDB | Evidência |
| --- | --- | --- | --- |
| UUID | Texto canônico e chave primária | BSON String em `_id` e referências | Consultas pelos UUIDs informados e rejeição de duplicidade na base |
| CPF | Texto de 11 dígitos com zeros preservados | BSON String e índice único | Normalização e conflito |
| Dinheiro | Centavos inteiros de 64 bits | Decimal128 com a mesma faixa aprovada | Conversão exata, valores extremos, preços históricos e totais |
| Instantes | Epoch em milissegundos | BSON Date | Instante anterior ao epoch, epoch zero e ausência da conclusão |
| Estados | Nomes textuais | BSON String | `ABERTA` e estados persistidos nos testes |
| Vínculos | Chaves estrangeiras e tabelas de composição | UUIDs explícitos e composição incorporada | Carga do histórico pelos dois módulos |

O SQLite representa ausência de data com SQL NULL. O MongoDB omite o campo opcional no BSON. O catálogo guarda preço vigente e o item mantém o preço histórico em ambos. A equivalência é local. A atualização da composição entre bancos, a coordenação de referências e a reconciliação de CPFs/UUIDs ficam para a segunda entrega.

## Segurança e privacidade

A revisão estática verificou as regras do `.gitignore`, exemplos HTTP sem segredos, consultas DAO parametrizadas, filtros MongoDB tipados, portas locais e exposição de saúde no Actuator. O tratamento de erros evita stack traces e URI de conexão nas respostas. Os valores de configuração do runner são fictícios e temporários. Nenhum banco SQLite, arquivo `.env` ou relatório gerado integra este commit.

Os endpoints locais retornam contato e CPF no cadastro. A API acadêmica ainda carece de autenticação, autorização individual e filtragem por identidade do usuário. Use dados fictícios e acesso local. A revisão não substitui auditoria de segurança de produção.

## Limitações e segunda entrega

RF21 a RF27, RN20 e os mecanismos de consistência distribuída permanecem previstos. A cobertura gráfica instrumentada é limitada pela execução do roteiro fora do Maven. O documento da [primeira entrega](11-primeira-entrega.md) consolida os resultados.

## Resultados, regressões e instalação limpa

| Comando | Aprovados | Falhas | Erros | Ignorados |
| --- | ---: | ---: | ---: | ---: |
| `mvn clean test` | 87 | 0 | 0 | 0 |
| `mvn -pl desktop-orm -am clean test` | 62 | 0 | 0 | 0 |
| `mvn -pl api-odm -am clean test` | 25 | 0 | 0 | 0 |
| `mvn clean package` | 87 | 0 | 0 | 0 |
| `mvn -pl api-odm -am -Pmongo-it verify` | 35 | 0 | 0 | 0 |
| `mvn -Pmongo-it clean verify` | 97 | 0 | 0 | 0 |
| `mvn -Pcoverage clean verify` | 87 | 0 | 0 | 0 |
| `mvn '-Pcoverage,mongo-it' clean verify` | 97 | 0 | 0 | 0 |

A suíte completa representa 62 testes Desktop, 13 unitários da API, 12 HTTP sem MongoDB, sete de integração MongoDB e três de ponta a ponta. Dos 62 Desktop, 19 são de domínio, três de mapeamento ORM, três de conversores, 20 de persistência SQLite, 13 de serviços e quatro de apresentação sem janela.

Uma cópia temporária obtida por `git archive` compilou os módulos sem artefatos anteriores, executou 87 testes na suíte padrão e 97 com MongoDB isolado recém-inicializado. O roteiro `VerificacaoGrafica` abriu uma janela JavaFX, executou o atendimento completo, reabriu a aplicação e recuperou a ordem entregue com total de R$ 101,00. Produziu dez capturas, com [registro do histórico](imagens/historico-regressao-etapa11.png). O roteiro automatizado fica fora dos totais JUnit.

O JAR da cópia temporária iniciou, cadastrou cliente e equipamento e abriu a solicitação `e2ce8553-1d20-4e4d-8f29-f436461c500c`, com HTTP 201, estado ABERTA e total 0,00. Após reinício do JAR, a consulta recuperou o registro pelo UUID. Actuator, OpenAPI e Swagger UI responderam HTTP 200. A inspeção BSON e a leitura de ordens completas foram exercitadas pelo Failsafe. Os processos foram encerrados e os volumes de teste preservados.

## Cobertura JaCoCo

O JaCoCo 0.8.14 gera HTML, XML e CSV em `target/site/jacoco/` de cada módulo. Execute `mvn -Pcoverage clean verify` para medir a suíte padrão ou `mvn '-Pcoverage,mongo-it' clean verify` para a suíte completa. Com `clean`, cada execução começa com um arquivo de dados novo. Na execução completa, Surefire e Failsafe escrevem no mesmo arquivo por módulo. O relatório combina sondas dessa execução, sem somar percentuais independentes. A propriedade exclusiva do agente preserva argumentos JVM em `argLine`. Nenhum pacote foi privado de instrumentação. [Documentação do JaCoCo prepare-agent](https://www.jacoco.org/jacoco/trunk/doc/prepare-agent-mojo.html).

| Módulo e suíte | Instruções | Linhas | Métodos | Ramificações |
| --- | ---: | ---: | ---: | ---: |
| Desktop padrão e completa | 49,4% | 52,6% | 59,9% | 38,5% |
| API padrão | 54,0% | 61,0% | 57,8% | 34,0% |
| API completa | 87,9% | 89,4% | 88,8% | 61,7% |

| Área ou classe na suíte completa | Linhas | Ramificações |
| --- | ---: | ---: |
| Desktop `model` | 97,4% | 92,7% |
| Desktop `persistence` | 84,9% | 80,0% |
| Desktop `persistence.converter` | 100,0% | 90,0% |
| Desktop `dao` | 90,8% | 60,5% |
| Desktop `service` | 95,3% | 88,6% |
| Desktop `OrdemServico` | 97,9% | 93,8% |
| Desktop `OrdemServicoService` | 96,3% | 88,9% |
| Desktop `ItemOrdemServicoDao` | 93,9% | 58,3% |
| Desktop `DatabaseManager` | 79,6% | 62,5% |
| API `model` | 96,6% | 80,6% |
| API `repository` | 100,0% | 80,0% |
| API `service` | 74,7% | 32,5% |
| API `controller` | 91,7% | 100,0% |
| API `mapper` | 100,0% | 100,0% |
| API `exception` | 86,4% | — |
| API `OrdemServicoDocument` | 95,7% | 88,9% |
| API `OrdemServicoService` | 100,0% | 71,4% |
| API `ClienteService` e `CatalogoService` (cada) | 50,0% | 0,0% |
| API `ApiExceptionHandler` | 81,3% | — |

As ramificações dos filtros de clientes e catálogo têm cobertura automatizada limitada. As classes de janela e controllers Desktop têm 0% no JaCoCo. As evidências JavaFX vêm do roteiro executado em processo separado. O símbolo — indica que o JaCoCo não encontrou ramificações na unidade de relatório.

## Integração contínua

O [workflow de CI](../.github/workflows/ci.yml) usa Ubuntu, Temurin 21, cache Maven e permissão somente de leitura. Os jobs padrão e Mongo são independentes. O job Mongo prepara um banco descartável no runner por Docker Compose. O job padrão dispensa o banco. Os jobs padrão e Mongo passaram na execução inicial da branch registrada no [GitHub Actions](https://github.com/SPD-ES-2026-2/grupo6/actions/runs/47566641696).

## Conclusão

As regressões confirmam os fluxos Desktop e API em bases independentes. A matriz, os relatórios JaCoCo e a CI deixam explícitas as evidências e os limites de cobertura desta entrega.
