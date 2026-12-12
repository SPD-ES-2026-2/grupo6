# Relatório individual — Primeira entrega

## SATE — Sistema de Assistência Técnica de Equipamentos

- **Discente** — Davi Duarte Neco
- **Matrícula** — 202302601
- **Disciplina** — Software para Persistência de Dados
- **Grupo** — 6 (integrante único)
- **Repositório** — https://github.com/SPD-ES-2026-2/grupo6

## 1. Introdução

Este relatório apresenta minhas contribuições para o desenvolvimento do SATE — Sistema de Assistência Técnica de Equipamentos. O projeto explora estratégias distintas de persistência de dados em duas aplicações independentes: um sistema Desktop com persistência relacional e uma API RESTful com persistência documental.

Na primeira entrega, o trabalho concentrou-se na construção e validação dessas aplicações. A comunicação e a sincronização entre os sistemas estão previstas para a segunda entrega.

## 2. Atividades desenvolvidas

Como único integrante do Grupo 6, assumi a responsabilidade por todas as atividades do projeto. Minha participação abrangeu planejamento, modelagem, desenvolvimento assistido por ferramentas de inteligência artificial, validação, documentação e versionamento incremental.

### 2.1. Planejamento e modelagem

O trabalho incluiu a definição do escopo, dos 27 requisitos funcionais, dos 14 requisitos não funcionais e das 20 regras de negócio. Foram elaborados diagramas de classes, componentes, sequência e estados, além dos modelos de persistência relacional e documental.

A modelagem contemplou relacionamentos 1:1, 1:N e N:M entre Cliente, Equipamento, Tecnico, OrdemServico, Diagnostico, Servico e ItemOrdemServico.

### 2.2. Aplicação Desktop

O desenvolvimento do módulo Desktop envolveu:

- Implementação das sete entidades de domínio e do mapeamento ORMLite.
- Configuração do SQLite, do esquema relacional e das restrições de integridade.
- Implementação dos sete DAOs, operações CRUD, consultas e transações.
- Organização dos casos de uso em cinco serviços de negócio.
- Controle do ciclo de atendimento, diagnóstico, composição do orçamento, aprovação, conclusão e entrega.
- Desenvolvimento da interface JavaFX com MVC, FXML e CSS, incluindo nove arquivos FXML.
- Consulta do histórico de manutenção e tratamento das falhas de negócio e persistência.

O módulo permite executar o atendimento completo, do cadastro do cliente à entrega do equipamento, com recuperação dos registros após reabertura da aplicação.

### 2.3. API RESTful e persistência documental

O desenvolvimento da API envolveu a configuração do Spring Boot, do MongoDB com Docker Compose e dos mecanismos de documentação e monitoramento por OpenAPI, Swagger e Actuator.

Foram implementados cinco documentos principais, cinco repositórios Spring Data, documentos incorporados para diagnóstico e itens, serviços, DTOs, mapeadores e controllers REST. A API disponibiliza cadastro de clientes e equipamentos, abertura de solicitações e consultas da situação, diagnóstico, itens, orçamento e histórico.

A autoridade sobre técnicos, catálogo e evolução técnica do atendimento permanece com o Desktop. Os bancos ainda operam independentemente.

### 2.4. Testes e qualidade

O desenvolvimento foi acompanhado por testes JUnit 5 de domínio, conversores, persistência, serviços, apresentação, contratos HTTP e integração com bancos reais. Foram configurados JaCoCo e GitHub Actions para mensurar a cobertura e automatizar as validações.

Também foram produzidas evidências gráficas da aplicação Desktop e respostas HTTP reais da API, utilizando dados fictícios e ambientes de teste isolados.

### 2.5. Documentação e versionamento

O trabalho foi organizado em etapas, branches e commits incrementais. A documentação inclui requisitos, regras de negócio, diagramas UML, instruções de instalação e execução, guias de utilização, matriz de rastreabilidade, relatório de qualidade e roteiro de demonstração.

## 3. Tecnologias utilizadas

| Tecnologia | Aplicação |
|---|---|
| Java 21 | Desenvolvimento dos módulos |
| Maven | Dependências, compilação e empacotamento |
| JavaFX, FXML e CSS | Interface gráfica Desktop |
| ORMLite e SQLite | Mapeamento e persistência relacional |
| Spring Boot e Spring Data MongoDB | API REST e mapeamento documental |
| MongoDB | Persistência documental |
| Docker e Docker Compose | Infraestrutura local |
| Swagger e OpenAPI | Documentação dos contratos REST |
| Spring Boot Actuator | Verificação da saúde da aplicação |
| JUnit 5 | Testes automatizados |
| JaCoCo | Cobertura de código |
| PlantUML | Modelagem |
| Git, GitHub e GitHub Actions | Versionamento e integração contínua |

## 4. Decisões técnicas

A independência dos módulos permite explorar as particularidades de cada tecnologia. No SQLite, foram adotadas sete tabelas, chaves estrangeiras e uma tabela associativa para o relacionamento entre ordens e serviços. No MongoDB, foram adotadas cinco coleções, incorporando diagnósticos e itens às ordens de serviço e utilizando referências para entidades independentes.

Os identificadores UUID são armazenados em representação textual nos dois bancos, preparando a futura integração. Os valores monetários utilizam BigDecimal no Java, centavos inteiros no SQLite e Decimal128 no MongoDB, evitando conversões por ponto flutuante. Os instantes utilizam UTC com precisão de milissegundos, representados por inteiros no SQLite e BSON Date no MongoDB.

A aprovação de orçamento compara a composição apresentada com a composição persistida, impedindo a aprovação silenciosa de um orçamento alterado. Os preços históricos dos itens são preservados mesmo após mudanças no catálogo.

## 5. Dificuldades encontradas e soluções adotadas

### 5.1. Ambiente de desenvolvimento

A preparação do ambiente envolveu compatibilidade entre versões Java e Maven e dificuldades na inicialização do Docker no Windows. A solução incluiu a padronização em Java 21, a habilitação dos recursos necessários ao WSL 2 e a validação do Docker Desktop.

### 5.2. Autenticação no GitHub

A publicação inicial dos commits foi bloqueada pela ausência de autenticação interativa. O Git Credential Manager permitiu autorizar a conta com permissão de escrita e publicar as branches, preservando os hashes e as autorias existentes.

### 5.3. Compatibilidade ORM e ODM

Representar o mesmo domínio em bancos com estruturas diferentes exigiu estabelecer formatos equivalentes para identificadores, valores monetários, datas e estados. A solução adotada mantém modelos independentes, mas semanticamente compatíveis.

### 5.4. Integridade e consistência

A persistência relacional utiliza constraints, chaves estrangeiras e transações. A persistência documental utiliza índices, validação das referências pelos serviços e atomicidade de operações em um documento. A configuração MongoDB standalone não oferece as mesmas garantias de transações multidocumento de um replica set.

### 5.5. Validação do atendimento

O cálculo do orçamento, a preservação de valores históricos e as transições de estado exigiram validações específicas. Foram utilizados métodos de negócio explícitos, transações e testes de rejeição de alterações indevidas, incluindo orçamento desatualizado e ordens encerradas.

### 5.6. Reprodutibilidade

A validação utilizou bancos temporários e uma cópia dos arquivos versionados, evitando dependência de bancos locais previamente preenchidos. Os testes padrão não exigem Docker; a suíte com MongoDB real é executada pelo perfil mongo-it.

## 6. Resultados alcançados

Foram implementados 20 dos 27 requisitos funcionais, correspondendo a 74,07% por contagem de requisitos. Esse percentual não equivale necessariamente à proporção do esforço total.

### 6.1. Testes automatizados

| Categoria | Aprovados |
|---|---:|
| Desktop: domínio, ORM, SQLite, serviços e apresentação | 62 |
| Unitários da API | 13 |
| HTTP sem MongoDB | 12 |
| Integração MongoDB | 7 |
| Ponta a ponta com HTTP e MongoDB reais | 3 |
| **Total** | **97** |

As validações finais reportaram zero falhas, erros ou testes ignorados. A suíte padrão aprovou 87 testes sem Docker, e os dois jobs da integração contínua da preparação da entrega passaram.

### 6.2. Cobertura de código

| Componente | Cobertura de linhas |
|---|---:|
| Desktop | 52,6% |
| Domínio Desktop | 97,4% |
| API — suíte padrão | 61,0% |
| API — incluindo MongoDB | 89,4% |

Os controllers JavaFX não foram exercitados pela suíte instrumentada, mas possuem evidências de execução gráfica. A cobertura de ramificações apresenta oportunidades de melhoria. A geração JavaDoc foi concluída nos dois módulos, com avisos de documentação incompleta em alguns membros públicos.

### 6.3. Evidências de funcionamento

O roteiro Desktop demonstrou uma ordem entregue com diagnóstico, dois serviços e total de R$ 101,00, recuperada após a reabertura da aplicação. Na API, o cadastro de clientes, equipamentos e solicitações foi validado com MongoDB real, inclusive após reinicialização da aplicação. Uma ordem completa preparada por fixture permitiu verificar diagnóstico, itens e orçamento de R$ 172,50; esse cenário não representa sincronização com o Desktop.

## 7. Evidências das contribuições individuais

Os commits abaixo registram as alterações, os arquivos e os resultados verificáveis sob a identidade Git de Davi Neco. As atividades contaram com apoio de ferramentas de inteligência artificial, conforme descrito na seção 9.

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
| Documentação | [86f9811](https://github.com/SPD-ES-2026-2/grupo6/commit/86f9811) · [db06920](https://github.com/SPD-ES-2026-2/grupo6/commit/db06920) · [ffd53ba](https://github.com/SPD-ES-2026-2/grupo6/commit/ffd53ba) · [78c96d1](https://github.com/SPD-ES-2026-2/grupo6/commit/78c96d1) | `docs/`, `README.md`, `PROGRESSO.md` | Guias, evidências, matriz de rastreabilidade e relatório de qualidade. |
| CI e revisão de qualidade | [bad090f](https://github.com/SPD-ES-2026-2/grupo6/commit/bad090f) · [2582145](https://github.com/SPD-ES-2026-2/grupo6/commit/2582145) · [ffd53ba](https://github.com/SPD-ES-2026-2/grupo6/commit/ffd53ba) | `pom.xml`, `.github/workflows/ci.yml`, `docs/10-relatorio-qualidade.md` | Instrumentação JaCoCo, jobs com e sem MongoDB e documentação dos resultados. |

## 8. Aprendizados e conhecimentos trabalhados

As atividades desenvolvidas permitiram trabalhar conceitos de mapeamento objeto-relacional e objeto-documental, normalização e incorporação de documentos, separação de responsabilidades, integridade referencial, transações, contratos REST, testes automatizados, configuração de infraestrutura e integração contínua.

A comparação das duas persistências evidencia a importância de preservar o significado dos dados independentemente de sua representação física. Também evidencia que compilação e cobertura de código, isoladamente, não substituem testes de comportamento com bancos reais.

## 9. Utilização de ferramentas de inteligência artificial

Foram utilizados ChatGPT e Codex como apoio ao planejamento, implementação, revisão de código, testes, documentação e resolução de problemas. O desenvolvimento seguiu um fluxo incremental, com acompanhamento dos relatórios de execução e registro das alterações no GitHub.

## 10. Próximas etapas e limitações

Os sete requisitos restantes, RF21 a RF27, destinam-se à integração entre os sistemas utilizando Redis, Lettuce, Pub/Sub, modelo canônico, publicadores, consumidores, transformação de mensagens, sincronização, idempotência e reconciliação. Essas funcionalidades ainda não foram implementadas.

A API destina-se ao ambiente acadêmico local, sem autenticação de usuários finais. A aprovação do orçamento não possui trilha independente de auditoria. As verificações de integridade entre coleções MongoDB e a responsividade da interface em grandes volumes também apresentam limitações documentadas.

## 11. Conclusão

A primeira entrega do SATE apresenta duas aplicações independentes e funcionais, utilizando estratégias complementares de persistência. O trabalho registrado abrange a estruturação do projeto, a modelagem, o desenvolvimento assistido dos módulos, a validação automatizada e a documentação.

Os 20 requisitos funcionais implementados e os 97 testes aprovados constituem evidências do resultado técnico alcançado. A arquitetura estabelece uma base para a integração prevista na segunda entrega.

## 12. Referências e documentação complementar

- [Repositório oficial](https://github.com/SPD-ES-2026-2/grupo6)
- [Documentação da primeira entrega](https://github.com/SPD-ES-2026-2/grupo6/blob/main/docs/11-primeira-entrega.md)
- [Modelagem](https://github.com/SPD-ES-2026-2/grupo6/blob/main/docs/04-modelagem.md)
- [Documentação do código](https://github.com/SPD-ES-2026-2/grupo6/blob/main/docs/05-documentacao-codigo.md)
- [Documentação dos testes](https://github.com/SPD-ES-2026-2/grupo6/blob/main/docs/06-testes.md)
- [Matriz de rastreabilidade](https://github.com/SPD-ES-2026-2/grupo6/blob/main/docs/09-matriz-rastreabilidade.md)
- [Relatório de qualidade](https://github.com/SPD-ES-2026-2/grupo6/blob/main/docs/10-relatorio-qualidade.md)
- [Integração contínua da preparação da entrega](https://github.com/SPD-ES-2026-2/grupo6/actions/runs/47568240764)

## 13. Segunda entrega

Como único integrante do Grupo 6, fui responsável pela integração entre Desktop ORM e API ODM. Estendi o modelo canônico e os adaptadores, preservei os UUIDs e usei revisões para sincronizar a composição da ordem. A demonstração automatizada abriu uma ordem por HTTP, executou o atendimento pelo serviço Desktop e recuperou o estado ENTREGUE e o valor de R$ 115,00 pela API.

| Contribuição | Evidência |
| --- | --- |
| Rotas Camel, Lettuce e fila persistente de encaminhamento | [91ba0eb](https://github.com/SPD-ES-2026-2/grupo6/commit/91ba0eb) |
| Adaptadores, outbox SQLite e documento de origem MongoDB | [57b00c5](https://github.com/SPD-ES-2026-2/grupo6/commit/57b00c5) |
| Sincronização de cadastros, ordem e exclusões | [a8a7b8a](https://github.com/SPD-ES-2026-2/grupo6/commit/a8a7b8a) |
| Teste do atendimento e tombstone | [0dd9c0d](https://github.com/SPD-ES-2026-2/grupo6/commit/0dd9c0d) |
| CI e documentação do atendimento | [3e0fd68](https://github.com/SPD-ES-2026-2/grupo6/commit/3e0fd68) · [7ccd129](https://github.com/SPD-ES-2026-2/grupo6/commit/7ccd129) |

Os [resultados da segunda entrega](../docs/15-entrega-final.md) indicam o que foi demonstrado e as limitações da verificação. Permanece a declaração de uso de ferramentas de inteligência artificial da seção 9.
