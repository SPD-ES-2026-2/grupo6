# Sistema de Assistência Técnica de Equipamentos (SATE)

Projeto acadêmico do Grupo 6 da disciplina de Persistência de Dados, no curso de Engenharia de Software.

O SATE organiza o atendimento de equipamentos eletrônicos desde a entrada até a entrega. O objetivo é demonstrar persistência relacional e documental, relacionamentos entre entidades e sincronização entre aplicações heterogêneas.

## Arquitetura proposta

| Diretório | Finalidade | Tecnologias |
| --- | --- | --- |
| `desktop-orm/` | Operação interna da assistência | JavaFX, MVC, ORMLite, SQLite |
| `api-odm/` | Solicitação e acompanhamento de atendimentos | Spring Boot, Spring Web, Spring Data MongoDB, Jackson |
| `integrador/` | Sincronização na segunda entrega acadêmica | Redis Pub/Sub, Lettuce |
| `docs/` | Documentação acadêmica e espaço para diagramas | Markdown, PlantUML |
| `relatorios/` | Relatórios acadêmicos | Markdown |
| `pom.xml` | Build dos dois módulos iniciais | Maven, Java 21 |

## Pré-requisitos

- JDK 21 e Maven 3.9.x para validar a estrutura.
- Git para versionamento.
- Docker com Compose para o MongoDB local da API. PlantUML 1.2025.4 gera os diagramas da modelagem.

Na raiz do repositório, execute `mvn validate`, `mvn clean test` e `mvn dependency:tree`. O módulo Desktop ORM inclui a interface JavaFX para cadastros, ordens e histórico, com persistência SQLite. O banco local padrão é `data/sate.db`. Os testes de integração usam bancos temporários. A API ODM cobre RF13 a RF20 com cadastro de clientes e equipamentos, abertura de solicitações e consulta do atendimento em MongoDB. Os bancos Desktop e API são independentes nesta entrega.

## Executar o Desktop

Na raiz, execute `mvn -pl desktop-orm javafx:run`. O [guia do usuário](docs/07-guia-usuario-desktop.md) apresenta o fluxo de atendimento, capturas da aplicação e instruções para usar um banco de demonstração separado.

## Executar a API REST

Configure as credenciais e a URI conforme o [guia da API](docs/08-guia-api-rest.md). Inicie o MongoDB com `docker compose up -d --wait mongodb` e a API com `mvn -pl api-odm spring-boot:run`. Use os [exemplos HTTP](docs/exemplos-api.http) para repetir o fluxo.

## Documentação

- [Introdução](docs/01-introducao.md)
- [Planejamento](docs/02-planejamento.md)
- [Divisão de tarefas](docs/03-divisao-tarefas.md)
- [Modelagem UML e de persistência](docs/04-modelagem.md)
- [Documentação de código](docs/05-documentacao-codigo.md)
- [Testes](docs/06-testes.md)
- [Requisitos](docs/requisitos.md), [regras de negócio](docs/regras-de-negocio.md) e [escopo](docs/escopo.md)
- [Acompanhamento](PROGRESSO.md)

- [Matriz de rastreabilidade](docs/09-matriz-rastreabilidade.md)
- [Relatório de qualidade e cobertura](docs/10-relatorio-qualidade.md)
