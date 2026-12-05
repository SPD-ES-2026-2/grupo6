# Requisitos

As operações CRUD respeitam as responsabilidades de cada aplicação e as [regras de negócio](regras-de-negocio.md). A coluna Tarefas remete aos identificadores da [divisão de tarefas](03-divisao-tarefas.md).

## Aplicação desktop ORM

| ID | Requisito funcional | Tarefas |
| --- | --- | --- |
| RF01 | Cadastrar, consultar, atualizar e excluir clientes. | T06, T07, T08 |
| RF02 | Cadastrar, consultar, atualizar e excluir equipamentos. | T06, T07, T08 |
| RF03 | Cadastrar, consultar, atualizar e excluir técnicos. | T06, T07, T08 |
| RF04 | Cadastrar, consultar, atualizar e excluir serviços. | T06, T07, T08 |
| RF05 | Criar ordens de serviço. | T07, T08 |
| RF06 | Atribuir técnicos às ordens de serviço. | T07, T08 |
| RF07 | Registrar diagnósticos de equipamentos. | T07, T08 |
| RF08 | Associar serviços às ordens de serviço. | T07, T08 |
| RF09 | Calcular o valor total da ordem de serviço. | T07, T13 |
| RF10 | Atualizar a situação da ordem de serviço. | T07, T08, T13 |
| RF11 | Consultar o histórico de manutenção de um equipamento. | T06, T08 |
| RF12 | Consultar ordens de serviço por cliente, técnico ou situação. | T06, T08 |

## Aplicação API REST ODM

| ID | Requisito funcional | Tarefas |
| --- | --- | --- |
| RF13 | Cadastrar e consultar clientes. | T12 |
| RF14 | Cadastrar e consultar equipamentos. | T12 |
| RF15 | Registrar solicitações de assistência técnica. | T12 |
| RF16 | Consultar ordens de serviço. | T12 |
| RF17 | Consultar a situação de uma ordem de serviço. | T12 |
| RF18 | Consultar diagnósticos e serviços realizados. | T12 |
| RF19 | Consultar o valor da manutenção. | T12 |
| RF20 | Consultar o histórico de manutenção dos equipamentos. | T12 |

## Integrador de entidades — Segunda entrega

| ID | Requisito funcional | Tarefas |
| --- | --- | --- |
| RF21 | Publicar eventos de inclusão de entidades. | T16, T17 |
| RF22 | Publicar eventos de atualização de entidades. | T16, T17 |
| RF23 | Publicar eventos de exclusão de entidades, quando permitida. | T16, T17 |
| RF24 | Receber eventos publicados pelos sistemas. | T16, T17 |
| RF25 | Converter dados entre os modelos ORM e ODM. | T16, T17 |
| RF26 | Sincronizar informações entre SQLite e MongoDB. | T16, T17 |
| RF27 | Registrar erros ocorridos durante a integração. | T16, T17 |

## Requisitos não funcionais

| ID | Categoria | Requisito | Tarefas |
| --- | --- | --- | --- |
| RNF01 | Arquitetura | A aplicação Desktop deverá utilizar o padrão MVC. | T03, T08 |
| RNF02 | Persistência | A aplicação Desktop deverá utilizar ORMLite e SQLite. | T04, T05, T06 |
| RNF03 | Persistência | A API deverá utilizar Spring Data MongoDB e MongoDB. | T10, T11 |
| RNF04 | Interoperabilidade | A API deverá utilizar HTTP e JSON. | T09, T12 |
| RNF05 | Integração | A comunicação entre aplicações deverá utilizar Redis Pub/Sub na segunda etapa. | T16, T17 |
| RNF06 | Usabilidade | A interface Desktop deverá ser simples e intuitiva. | T08 |
| RNF07 | Manutenibilidade | O código deverá ser organizado em camadas com responsabilidades distintas. | T03, T07, T08, T12 |
| RNF08 | Testabilidade | As classes de domínio e persistência deverão possuir testes automatizados. | T13, T17 |
| RNF09 | Documentação | O projeto deverá possuir documentação Markdown e JavaDoc. | T02, T14 |
| RNF10 | Versionamento | O código-fonte deverá ser mantido no repositório oficial GitHub. | T01, T15 |
| RNF11 | Integridade | O sistema deverá validar os dados antes da persistência. | T07, T12, T13 |
| RNF12 | Portabilidade | O projeto deverá utilizar Maven para gerenciamento de dependências e compilação. | T01 |
| RNF13 | Consistência | A integração deverá prevenir duplicações e ciclos de republicação de eventos. | T16, T17 |
| RNF14 | Privacidade | Os dados dos clientes deverão ser utilizados exclusivamente para as finalidades do sistema. | T07, T10, T12, T14 |

## Diretrizes complementares

- Usar Java, organizar as responsabilidades em camadas e manter regras de negócio fora da interface e dos controllers.
- Validar dados e relacionamentos na camada de negócio e reforçar as restrições na persistência quando viável.
- Usar configurações externas para informações sensíveis e dados fictícios na demonstração acadêmica.
- Documentar a instalação e a execução.
- Usar identificadores globais para sincronizar entidades e garantir que o reprocessamento de eventos seja idempotente.
