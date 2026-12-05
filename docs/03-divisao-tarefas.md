# Divisão de tarefas

Proposta de backlog local. Os identificadores são referências de planejamento para as dependências. Responsáveis e prazos serão definidos pelo grupo.

| ID | Título | Descrição | Critério de aceitação | Depende de | Responsável | Prazo | Situação |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T01 | Organizar o repositório | Preparar a estrutura, o build e as exclusões do Git. | Reator reconhece desktop e API, e os comandos Maven definidos passam. | — | A definir | A definir | Preparada na branch |
| T02 | Documentar os requisitos | Consolidar responsabilidades, regras e escopo. | RF01–RF27, RNF01–RNF14 e RN01–RN20 documentados. Os requisitos funcionais e não funcionais estão associados às tarefas. | T01 | A definir | A definir | Documentada na branch |
| T03 | Elaborar a modelagem UML | Modelar domínio, componentes, sequências e estados. | Cinco diagramas UML e o modelo relacional renderizados, com cardinalidades e transições conferidas. Modelo documental registrado. | T02 | A definir | A definir | Concluída |
| T04 | Implementar as entidades ORM | Mapear as sete entidades com ORMLite. | Atributos, associações e identidade coerentes com o UML, com testes de domínio e do mapeamento. | T03 | A definir | A definir | Concluída |
| T05 | Configurar a persistência SQLite | Definir conexão, criação do esquema e integridade referencial. | Esquema v1 inicializa e preserva registros. Chaves estrangeiras, índices e restrições verificados em SQLite real. | T04 | A definir | A definir | Concluída |
| T06 | Implementar os DAOs | Encapsular operações relacionais. | Sete DAOs com CRUD, consultas parametrizadas, carga de composição e testes de transações. | T05 | A definir | A definir | Concluída |
| T07 | Implementar regras de negócio | Validar operações do atendimento na camada de serviços. | Cadastros e ciclo completo validados pelos serviços, com aprovação, rollback e recuperação do histórico. | T06 | A definir | A definir | Concluída |
| T08 | Implementar a interface JavaFX | Construir telas e controllers MVC para os fluxos internos. | Cadastros, orçamento, entrega e histórico verificados em uma janela JavaFX com banco temporário. | T07 | A definir | A definir | Concluída |
| T09 | Configurar a API Spring Boot | Criar entrada da API e configuração externa. | Aplicação inicializa com perfil local e parâmetros externos. | T01, T03 | A definir | A definir | Concluída |
| T10 | Configurar o MongoDB | Definir conexão de desenvolvimento e configuração externa. | Conexão local verificável com dados fictícios e sem credenciais versionadas. | T09 | A definir | A definir | Concluída |
| T11 | Implementar a modelagem ODM | Definir documentos, referências e dados incorporados. | Decisões justificadas e persistência coerente com os acessos previstos. | T03, T10 | A definir | A definir | Concluída |
| T12 | Implementar os endpoints REST | Expor cadastro e acompanhamento com DTOs e validação. | Rotas, respostas e erros são verificáveis por requisições HTTP. | T11 | A definir | A definir | Concluída |
| T13 | Implementar testes unitários | Testar domínio e serviços dos módulos. | Suíte executável no Maven com casos válidos, limites e erros. | T07, T12 | A definir | A definir | Em andamento |
| T14 | Documentar instalação e execução | Registrar pré-requisitos, build, configuração e exemplos HTTP. | Instruções reproduzíveis e exemplos conferidos. | T08, T12 | A definir | A definir | Concluída |
| T15 | Preparar a entrega parcial | Conferir requisitos, testes e documentação antes do ZIP. | Conteúdo aprovado integrado à main e ZIP conferido. | T13, T14 | A definir | A definir | A fazer |
| T16 | Implementar o integrador Redis | Estudar a referência docente e sincronizar eventos por Redis Pub/Sub e Lettuce. | Eventos de inclusão, atualização e exclusão convergem sem duplicidade ou republicação circular, com falhas registradas. | T15 | A definir | A definir | A fazer |
| T17 | Implementar testes de integração | Validar persistência real, endpoints e sincronização. | Cenários de CRUD, idempotência e sincronização possuem resultados registrados. | T16 | A definir | A definir | A fazer |
| T18 | Preparar a entrega final | Validar documentação, aplicações e integrador. | Execução reproduzível e evidências consolidadas na entrega. | T17 | A definir | A definir | A fazer |

## Rastreabilidade

A matriz em [Requisitos](requisitos.md) indica as tarefas associadas a cada RF e RNF. As associações orientam a implementação e a verificação do escopo.
