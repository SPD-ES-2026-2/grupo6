# Matriz de rastreabilidade do SATE

A classificação considera o comportamento demonstrado na etapa 11. **Implementado com validação parcial** identifica um comportamento existente com uma parte ainda sem evidência suficiente. **Previsto para a segunda entrega** indica uma capacidade fora desta entrega, sem evidência de implementação. As demais classificações do projeto são **Implementado sem teste específico** e **Pendente**.

Nos requisitos, a segunda coluna aponta para a regra de negócio quando há relação direta. Nas linhas RN, ela identifica a própria regra. Os nomes das classes levam ao inventário pelo [relatório de qualidade](10-relatorio-qualidade.md#inventário). Os enunciados oficiais estão em [requisitos](requisitos.md) e [regras de negócio](regras-de-negocio.md).

## Requisitos funcionais

| Código | Regra associada | Módulo | Componente | Evidência específica | Tipo | Situação |
| --- | --- | --- | --- | --- | --- | --- |
| RF01 | RN01,RN18,RN19 | Desktop | ClienteService e ClientesController | AtendimentoServiceTest, DaoSqliteTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF02 | RN01,RN02,RN18,RN19 | Desktop | EquipamentoService e EquipamentosController | AtendimentoServiceTest, DaoSqliteTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF03 | RN06,RN18,RN19 | Desktop | TecnicoService e TecnicosController | DaoSqliteTest, AtendimentoServiceTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF04 | RN08,RN09,RN12,RN18 | Desktop | ServicoService e ServicosController | DaoSqliteTest, AtendimentoServiceTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF05 | RN03–RN05,RN19 | Desktop | OrdemServicoService e OrdensController | AberturaDesktopTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF06 | RN05,RN06 | Desktop | OrdemServicoService | DaoSqliteTest, AtendimentoServiceTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF07 | RN07 | Desktop | OrdemServicoService e DiagnosticoDao | DiagnosticoTest, DaoSqliteTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF08 | RN08,RN09,RN11,RN13,RN16 | Desktop | ItemOrdemServicoDao e OrdemServicoService | DaoSqliteTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF09 | RN10–RN13 | Desktop | OrdemServicoService e ItemOrdemServicoDao | OrdemServicoTest, EsquemaSqliteTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF10 | RN14–RN17 | Desktop | OrdemServicoService e StatusOrdemServico | AtendimentoServiceTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF11 | RN03,RN11,RN18 | Desktop | HistoricoController e OrdemServicoDao | AtendimentoServiceTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RF12 | RN01,RN03,RN06 | Desktop | OrdemServicoDao e OrdensController | DaoSqliteTest | Surefire | Implementado e testado |
| RF13 | RN01,RN19 | API | ClienteController e ClienteService | ContratosRestTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RF14 | RN01,RN02,RN19 | API | EquipamentoController e EquipamentoService | CasosDeUsoTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RF15 | RN03–RN05,RN19 | API | OrdemServicoController e OrdemServicoService | CasosDeUsoTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RF16 | RN03,RN06 | API | OrdemServicoConsultas e OrdemServicoController | PersistenciaDocumentalIT e FluxoHttpIT | Failsafe | Implementado e testado |
| RF17 | RN15–RN17 | API | OrdemServicoController e SituacaoOrdemDto | FluxoHttpIT | Failsafe | Implementado e testado |
| RF18 | RN07–RN09,RN11 | API | OrdemServicoController e ApiMapper | ContratosRestTest, FluxoHttpIT e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RF19 | RN10–RN13 | API | OrdemServicoDocument e OrcamentoDto | DocumentosTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RF20 | RN03,RN11,RN18 | API | OrdemServicoConsultas e EquipamentoController | FluxoHttpIT e PersistenciaDocumentalIT | Failsafe | Implementado e testado |
| RF21 | RN19,RN20 | Desktop, API e Integrador | Publicação de inclusões e da solicitação aberta por HTTP | ClientesEntreBancosIT | Failsafe com SQLite, MongoDB e Redis | Implementado e testado |
| RF22 | RN19,RN20 | Desktop e Integrador | Publicação de snapshots de atualização e evolução técnica | ClientesEntreBancosIT | Failsafe | Implementado e testado |
| RF23 | RN18–RN20 | Desktop e API | Exclusão permitida com tombstone no destino | ClientesEntreBancosIT | Failsafe, catálogo sem vínculo e proteção do histórico | Implementado com validação parcial |
| RF24 | RN19,RN20 | Desktop, API e Integrador | Recebimento de comandos nos destinos | ClientesEntreBancosIT | Failsafe | Implementado e testado |
| RF25 | RN10–RN14,RN19 | Desktop, API e Integrador | Conversão de cadastros e ordem para o modelo canônico | ContratoEventosTest e ClientesEntreBancosIT | Surefire e Failsafe | Implementado e testado |
| RF26 | RN19,RN20 | Desktop, API e Integrador | Sincronização dos cadastros e atendimento completo | ClientesEntreBancosIT | Failsafe | Implementado e testado |
| RF27 | RN20 | Integrador | Rejeições sanitizadas e falhas de entrega | RotasTest, RedisRotasIT | Surefire e Failsafe | Implementado com validação parcial |

## Requisitos não funcionais

| Código | Regra associada | Módulo | Componente | Evidência específica | Tipo | Situação |
| --- | --- | --- | --- | --- | --- | --- |
| RNF01 | — | Desktop | Controllers, FXML e serviços | VerificacaoGrafica, código e diagrama de componentes | roteiro JavaFX e revisão e execução | Implementado e testado |
| RNF02 | RN01–RN14 | Desktop | DatabaseManager e ORMLite | EsquemaSqliteTest, MapeamentoOrmTest e DaoSqliteTest | Surefire | Implementado e testado |
| RNF03 | RN01–RN14 | API | MongoRepository, MongoTemplate e documentos | PersistenciaDocumentalIT e MongoConnectivityIT | Failsafe | Implementado e testado |
| RNF04 | — | API | Spring MVC e DTOs | ContratosRestTest, ApiContextTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RNF05 | RN20 | Integrador | Comunicação Redis Pub/Sub por canais de origem e destino | RedisRotasIT e ClientesEntreBancosIT | Failsafe | Implementado e testado |
| RNF06 | — | Desktop | Fluxos e telas JavaFX | VerificacaoGrafica cobre operações, sem avaliação com usuários | roteiro JavaFX | Implementado com validação parcial |
| RNF07 | — | Desktop e API | Pacotes, serviços, controllers e persistência | Revisão de código e diagrama de componentes | revisão e execução | Implementado e testado |
| RNF08 | — | Desktop e API | JUnit, Surefire e Failsafe | Relatórios Maven das duas suítes | Surefire e Failsafe | Implementado e testado |
| RNF09 | — | Desktop e API | Markdown e JavaDoc | Revisão das classes e guias versionados | revisão e execução | Implementado e testado |
| RNF10 | — | Repositório | GitHub e main | Histórico Git remoto | revisão e execução | Implementado e testado |
| RNF11 | RN01–RN18 | Desktop e API | Serviços, documentos e índices | AtendimentoServiceTest, ContratosRestTest, EsquemaSqliteTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RNF12 | — | Desktop e API | POM pai e módulos | Build e execução em árvore obtida por git archive | revisão e execução e Surefire | Implementado e testado |
| RNF13 | RN19,RN20 | Integrador e destinos | Idempotência, revisões e proteção de réplicas | ClientesEntreBancosIT | Failsafe | Implementado com validação parcial |
| RNF14 | — | Desktop e API | Loopback, validação e tratamento de erros | Revisão de exposição e ContratosRestTest, sem controle de acesso por usuário | revisão e execução e Surefire | Implementado com validação parcial |

## Regras de negócio

| Código | Regra associada | Módulo | Componente | Evidência específica | Tipo | Situação |
| --- | --- | --- | --- | --- | --- | --- |
| RN01 | RN01 | Desktop e API | EquipamentoDao e EquipamentoRepository | DaoSqliteTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN02 | RN02 | Desktop e API | Equipamento, EquipamentoDocument e serviços | EquipamentoTest, EsquemaSqliteTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RN03 | RN03 | Desktop e API | OrdemServicoDao e OrdemServicoConsultas | DaoSqliteTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN04 | RN04 | Desktop e API | OrdemServico, OrdemServicoDocument e serviços | EsquemaSqliteTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RN05 | RN05 | Desktop e API | Abertura da ordem | AberturaDesktopTest, CasosDeUsoTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RN06 | RN06 | Desktop e API | Ordens por técnico | DaoSqliteTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN07 | RN07 | Desktop e API | DiagnosticoDao e diagnóstico incorporado | DiagnosticoTest, DaoSqliteTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN08 | RN08 | Desktop e API | Itens associados à ordem | OrdemServicoTest, VerificacaoGrafica e PersistenciaDocumentalIT | Surefire e roteiro JavaFX e Failsafe | Implementado e testado |
| RN09 | RN09 | Desktop e API | ItemOrdemServicoDao e itens.servicoId | DaoSqliteTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN10 | RN10 | Desktop e API | Total e composição da ordem | OrdemServicoTest, DocumentosTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN11 | RN11 | Desktop e API | Preço histórico do item | ItemOrdemServicoTest, AtendimentoServiceTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN12 | RN12 | Desktop e API | CentavosPersister e Valores.dinheiro | ServicoTest, EsquemaSqliteTest e DocumentosTest | Surefire | Implementado e testado |
| RN13 | RN13 | Desktop e API | ItemOrdemServico e ItemOrdemServicoEmbedded | ItemOrdemServicoTest, EsquemaSqliteTest e DocumentosTest | Surefire | Implementado e testado |
| RN14 | RN14 | Desktop e API | Datas da ordem | AtendimentoServiceTest, EsquemaSqliteTest, DocumentosTest e PersistenciaDocumentalIT | Surefire e Failsafe | Implementado e testado |
| RN15 | RN15 | Desktop | OrdemServicoService e orçamento apresentado | OrdemServicoTest, AtendimentoServiceTest e VerificacaoGrafica | Surefire e roteiro JavaFX | Implementado e testado |
| RN16 | RN16 | Desktop | OrdemServico e ItemOrdemServicoDao | DaoSqliteTest e AtendimentoServiceTest | Surefire | Implementado e testado |
| RN17 | RN17 | Desktop | StatusOrdemServico e OrdemServico | OrdemServicoTest e AtendimentoServiceTest | Surefire | Implementado e testado |
| RN18 | RN18 | Desktop e API | FKs, serviços, histórico e ausência de DELETE na API | DaoSqliteTest, AtendimentoServiceTest, ContratosRestTest e FluxoHttpIT | Surefire e Failsafe | Implementado e testado |
| RN19 | RN19 | Desktop e API | Preservação de UUID textual e vínculos | ClientesEntreBancosIT | Failsafe | Implementado e testado |
| RN20 | RN20 | Integrador e destinos | Evento repetido e revisão obsoleta, incluindo tombstone | ClientesEntreBancosIT e RedisRotasIT | Failsafe | Implementado com validação parcial |
