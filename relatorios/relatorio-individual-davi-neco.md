# Relatório individual de Davi Neco — minuta

Minuta sujeita à revisão e à complementação por Davi Neco. A atribuição abaixo segue a autoria registrada no histórico até a `main` de referência `4f08f72`. Ela descreve alterações versionadas. Responsabilidades acordadas, participação fora do Git e uso de ferramentas devem ser confirmados pelo integrante conforme as orientações da disciplina.

Projeto SATE, disciplina de Persistência de Dados, Grupo 6. Identidade de autoria no Git registrada como **Davi Neco**.

## Contribuições comprovadas

As mudanças representativas abaixo foram registradas em 5 de dezembro de 2026. O conteúdo de cada alteração pode ser conferido pelo link do commit.

| Categoria | Commits | Arquivos ou diretórios | Resultado verificável |
| --- | --- | --- | --- |
| Planejamento | [0939071](https://github.com/SPD-ES-2026-2/grupo6/commit/0939071) · [dc1dafe](https://github.com/SPD-ES-2026-2/grupo6/commit/dc1dafe) | `docs/01-introducao.md`, `docs/02-planejamento.md`, `docs/escopo.md` | Introdução, objetivos e escopo versionados. |
| Estrutura e build | [415dec9](https://github.com/SPD-ES-2026-2/grupo6/commit/415dec9) · [00c96b0](https://github.com/SPD-ES-2026-2/grupo6/commit/00c96b0) | `pom.xml`, `desktop-orm/pom.xml`, `api-odm/pom.xml` | Reator Maven com dois módulos e Java 21. |
| Modelagem UML | [82fbd36](https://github.com/SPD-ES-2026-2/grupo6/commit/82fbd36) · [7769d55](https://github.com/SPD-ES-2026-2/grupo6/commit/7769d55) · [40024e4](https://github.com/SPD-ES-2026-2/grupo6/commit/40024e4) · [523da80](https://github.com/SPD-ES-2026-2/grupo6/commit/523da80) | `docs/diagramas/` | Classes, componentes, sequências e ciclo de estados renderizados. |
| Modelagem persistente | [1c6029a](https://github.com/SPD-ES-2026-2/grupo6/commit/1c6029a) · [927b9ab](https://github.com/SPD-ES-2026-2/grupo6/commit/927b9ab) | `docs/diagramas/modelo-relacional.puml`, `docs/diagramas/modelo-documental.md` | Modelos SQLite e MongoDB documentados. |
| Entidades ORM | [9c295c3](https://github.com/SPD-ES-2026-2/grupo6/commit/9c295c3) · [af86c10](https://github.com/SPD-ES-2026-2/grupo6/commit/af86c10) | `desktop-orm/src/main/java/br/ufg/sate/desktop/model/` | Cadastros e composição da ordem com identidade global. |
| Conversores | [1539f67](https://github.com/SPD-ES-2026-2/grupo6/commit/1539f67) | `desktop-orm/src/main/java/br/ufg/sate/desktop/persistence/converter/` | Conversão de centavos e datas em milissegundos. |
| SQLite | [8c9efd1](https://github.com/SPD-ES-2026-2/grupo6/commit/8c9efd1) | `desktop-orm/src/main/java/br/ufg/sate/desktop/persistence/` | Esquema, conexão e transações. |
| DAOs | [99e3a22](https://github.com/SPD-ES-2026-2/grupo6/commit/99e3a22) · [0de5bb4](https://github.com/SPD-ES-2026-2/grupo6/commit/0de5bb4) | `desktop-orm/src/main/java/br/ufg/sate/desktop/dao/` | Cadastros, ordens e relacionamentos com consultas verificáveis. |
| Serviços | [fadf169](https://github.com/SPD-ES-2026-2/grupo6/commit/fadf169) · [f2de1fc](https://github.com/SPD-ES-2026-2/grupo6/commit/f2de1fc) | `desktop-orm/src/main/java/br/ufg/sate/desktop/service/` | Cadastros e ciclo de atendimento com aprovação do orçamento. |
| Interface JavaFX | [65b5d2f](https://github.com/SPD-ES-2026-2/grupo6/commit/65b5d2f) · [4098d12](https://github.com/SPD-ES-2026-2/grupo6/commit/4098d12) | `desktop-orm/src/main/java/br/ufg/sate/desktop/controller/`, `desktop-orm/src/main/resources/` | Navegação, formulários, atendimento e histórico. |
| Spring Boot e MongoDB | [c621c40](https://github.com/SPD-ES-2026-2/grupo6/commit/c621c40) · [e30eec5](https://github.com/SPD-ES-2026-2/grupo6/commit/e30eec5) | `api-odm/pom.xml`, `api-odm/src/main/`, `compose.yaml`, `docker/mongodb/` | API executável, saúde, OpenAPI e banco local autenticado. |
| ODM e REST | [743cda5](https://github.com/SPD-ES-2026-2/grupo6/commit/743cda5) · [8827943](https://github.com/SPD-ES-2026-2/grupo6/commit/8827943) | `api-odm/src/main/java/br/ufg/sate/api/` | Documentos, índices, cadastros, solicitações e consultas. |
| Testes | [9764a61](https://github.com/SPD-ES-2026-2/grupo6/commit/9764a61) · [7ade0a8](https://github.com/SPD-ES-2026-2/grupo6/commit/7ade0a8) · [d7cee56](https://github.com/SPD-ES-2026-2/grupo6/commit/d7cee56) · [ad7f5c9](https://github.com/SPD-ES-2026-2/grupo6/commit/ad7f5c9) · [c57b808](https://github.com/SPD-ES-2026-2/grupo6/commit/c57b808) · [e37db78](https://github.com/SPD-ES-2026-2/grupo6/commit/e37db78) | `desktop-orm/src/test/`, `api-odm/src/test/` | Casos de domínio, persistência, contratos, interface e ponta a ponta. |
| Documentação | [86f9811](https://github.com/SPD-ES-2026-2/grupo6/commit/86f9811) · [db06920](https://github.com/SPD-ES-2026-2/grupo6/commit/db06920) · [ffd53ba](https://github.com/SPD-ES-2026-2/grupo6/commit/ffd53ba) | `docs/`, `README.md`, `PROGRESSO.md` | Guias, evidências, matriz de rastreabilidade e relatório de qualidade. |
| CI e revisão de qualidade | [bad090f](https://github.com/SPD-ES-2026-2/grupo6/commit/bad090f) · [2582145](https://github.com/SPD-ES-2026-2/grupo6/commit/2582145) · [ffd53ba](https://github.com/SPD-ES-2026-2/grupo6/commit/ffd53ba) | `pom.xml`, `.github/workflows/ci.yml`, `docs/10-relatorio-qualidade.md` | Instrumentação JaCoCo, jobs com e sem MongoDB e documentação dos resultados. |

A evidência de funcionamento e os limites de cobertura estão no [relatório de qualidade](../docs/10-relatorio-qualidade.md). O [histórico do projeto](../docs/03-divisao-tarefas.md#evidências-verificáveis-de-execução) distingue alterações de conteúdo e merges.

## Campos para revisão e preenchimento individual

- Responsabilidades combinadas com o grupo e contribuições fora do Git.
- Dificuldades encontradas, decisões discutidas e soluções adotadas.
- Aprendizados pessoais e planos acordados para a segunda entrega.
- Declarações adicionais solicitadas pela disciplina e conclusão pessoal.
