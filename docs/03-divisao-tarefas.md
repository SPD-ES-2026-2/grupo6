# Divisão de tarefas

O backlog registra as atividades e suas dependências. Davi Duarte Neco é o único integrante do Grupo 6 e responde por todas as atividades. Os prazos sem confirmação permanecem como “A definir”. A autoria observada no Git documenta alterações versionadas.

| ID | Título | Descrição | Critério de aceitação | Depende de | Responsável | Prazo | Situação |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T01 | Organizar o repositório | Preparar a estrutura, o build e as exclusões do Git. | Reator reconhece desktop e API, e os comandos Maven definidos passam. | — | Davi Duarte Neco | A definir | Concluída |
| T02 | Documentar os requisitos | Consolidar responsabilidades, regras e escopo. | RF01–RF27, RNF01–RNF14 e RN01–RN20 documentados. Os requisitos funcionais e não funcionais estão associados às tarefas. | T01 | Davi Duarte Neco | A definir | Concluída |
| T03 | Elaborar a modelagem UML | Modelar domínio, componentes, sequências e estados. | Cinco diagramas UML e o modelo relacional renderizados, com cardinalidades e transições conferidas. Modelo documental registrado. | T02 | Davi Duarte Neco | A definir | Concluída |
| T04 | Implementar as entidades ORM | Mapear as sete entidades com ORMLite. | Atributos, associações e identidade coerentes com o UML, com testes de domínio e do mapeamento. | T03 | Davi Duarte Neco | A definir | Concluída |
| T05 | Configurar a persistência SQLite | Definir conexão, criação do esquema e integridade referencial. | Esquema v1 inicializa e preserva registros. Chaves estrangeiras, índices e restrições verificados em SQLite real. | T04 | Davi Duarte Neco | A definir | Concluída |
| T06 | Implementar os DAOs | Encapsular operações relacionais. | Sete DAOs com CRUD, consultas parametrizadas, carga de composição e testes de transações. | T05 | Davi Duarte Neco | A definir | Concluída |
| T07 | Implementar regras de negócio | Validar operações do atendimento na camada de serviços. | Cadastros e ciclo completo validados pelos serviços, com aprovação, rollback e recuperação do histórico. | T06 | Davi Duarte Neco | A definir | Concluída |
| T08 | Implementar a interface JavaFX | Construir telas e controllers MVC para os fluxos internos. | Cadastros, orçamento, entrega e histórico verificados em uma janela JavaFX com banco temporário. | T07 | Davi Duarte Neco | A definir | Concluída |
| T09 | Configurar a API Spring Boot | Criar entrada da API e configuração externa. | Aplicação inicializa com perfil local e parâmetros externos. | T01, T03 | Davi Duarte Neco | A definir | Concluída |
| T10 | Configurar o MongoDB | Definir conexão de desenvolvimento e configuração externa. | Conexão local verificável com dados fictícios e sem credenciais versionadas. | T09 | Davi Duarte Neco | A definir | Concluída |
| T11 | Implementar a modelagem ODM | Definir documentos, referências e dados incorporados. | Decisões justificadas e persistência coerente com os acessos previstos. | T03, T10 | Davi Duarte Neco | A definir | Concluída |
| T12 | Implementar os endpoints REST | Expor cadastro e acompanhamento com DTOs e validação. | Rotas, respostas e erros são verificáveis por requisições HTTP. | T11 | Davi Duarte Neco | A definir | Concluída |
| T13 | Implementar testes unitários | Testar domínio e serviços dos módulos. | Suíte executável no Maven com casos válidos, limites e erros. | T07, T12 | Davi Duarte Neco | A definir | Concluída |
| T14 | Documentar instalação e execução | Registrar pré-requisitos, build, configuração e exemplos HTTP. | Instruções reproduzíveis e exemplos conferidos. | T08, T12 | Davi Duarte Neco | A definir | Concluída |
| T15 | Preparar a entrega parcial | Conferir requisitos, testes e documentação antes do ZIP. | Conteúdo aprovado integrado à main e ZIP conferido. | T13, T14 | Davi Duarte Neco | A definir | Preparação técnica e relatório individual de Davi Duarte Neco concluídos. Publicação no fórum pendente. |
| T16 | Implementar o integrador Redis | Estudar a referência docente e sincronizar eventos por Redis Pub/Sub e Lettuce. | Eventos de inclusão, atualização e exclusão convergem sem duplicidade ou republicação circular, com falhas registradas. | T15 | Davi Duarte Neco | A definir | A fazer |
| T17 | Implementar testes de integração | Validar persistência real, endpoints e sincronização. | Cenários de CRUD, idempotência e sincronização possuem resultados registrados. | T16 | Davi Duarte Neco | A definir | A fazer |
| T18 | Preparar a entrega final | Validar documentação, aplicações e integrador. | Execução reproduzível e evidências consolidadas na entrega. | T17 | Davi Duarte Neco | A definir | A fazer |

## Rastreabilidade

A matriz em [Requisitos](requisitos.md) indica as tarefas associadas a cada RF e RNF. As associações orientam a implementação e a verificação do escopo.

## Evidências verificáveis de execução

A auditoria considera a `main` até `4f08f72`, antes das alterações desta etapa. O histórico contém 55 commits, sendo 46 mudanças sem merge e nove merges. A autoria Git registra 54 commits de Davi Neco, incluindo os nove merges, e um commit inicial de Marcelo Akira Inuzuka, de 1º de dezembro de 2026, que adicionou README e exclusões Git. Os commits de Davi Neco aqui referenciados são de 5 de dezembro de 2026. Os números descrevem o histórico e não medem esforço nem comprovam atividades fora do Git.

| Atividades | Evidências de conteúdo |
| --- | --- |
| T01–T02, estrutura, configuração e requisitos | [415dec9](https://github.com/SPD-ES-2026-2/grupo6/commit/415dec9), [00c96b0](https://github.com/SPD-ES-2026-2/grupo6/commit/00c96b0) e [da8d89a](https://github.com/SPD-ES-2026-2/grupo6/commit/da8d89a) |
| T03–T07, modelagem, ORM, SQLite, DAOs e serviços | [b034076](https://github.com/SPD-ES-2026-2/grupo6/commit/b034076), [9c295c3](https://github.com/SPD-ES-2026-2/grupo6/commit/9c295c3), [8c9efd1](https://github.com/SPD-ES-2026-2/grupo6/commit/8c9efd1), [0de5bb4](https://github.com/SPD-ES-2026-2/grupo6/commit/0de5bb4) e [f2de1fc](https://github.com/SPD-ES-2026-2/grupo6/commit/f2de1fc) |
| T08–T12, interface, API, Compose, ODM e endpoints | [4098d12](https://github.com/SPD-ES-2026-2/grupo6/commit/4098d12), [c621c40](https://github.com/SPD-ES-2026-2/grupo6/commit/c621c40), [e30eec5](https://github.com/SPD-ES-2026-2/grupo6/commit/e30eec5), [743cda5](https://github.com/SPD-ES-2026-2/grupo6/commit/743cda5) e [8827943](https://github.com/SPD-ES-2026-2/grupo6/commit/8827943) |
| T13–T14, testes, cobertura, CI e documentação | [c57b808](https://github.com/SPD-ES-2026-2/grupo6/commit/c57b808), [e37db78](https://github.com/SPD-ES-2026-2/grupo6/commit/e37db78), [bad090f](https://github.com/SPD-ES-2026-2/grupo6/commit/bad090f), [2582145](https://github.com/SPD-ES-2026-2/grupo6/commit/2582145) e [ffd53ba](https://github.com/SPD-ES-2026-2/grupo6/commit/ffd53ba) |
| T15, preparação acadêmica | [Documento consolidado](11-primeira-entrega.md), [roteiro](12-roteiro-demonstracao.md) e [acompanhamento](../PROGRESSO.md) |

O [commit inicial](https://github.com/SPD-ES-2026-2/grupo6/commit/bb3fb1c) é separado das contribuições de implementação. Os merges registram integração das branches. O [relatório individual de Davi Duarte Neco](../relatorios/relatorio-individual-davi-neco.md) detalha os arquivos por categoria. Davi Duarte Neco é o único discente responsável pelas contribuições do Grupo 6.

## Issues

Em 5 de dezembro de 2026, a busca por issues do repositório oficial não retornou registros abertos ou fechados. O backlog acima é a referência local. Para a segunda entrega, a organização proposta é abrir issues prospectivas para eventos, transformação, reconciliação e testes e registrá-las sob responsabilidade de Davi Duarte Neco. A auditoria não criou issues retrospectivas.
