# Primeira entrega do SATE

## 1. Identificação do projeto

SATE — Sistema de Assistência Técnica de Equipamentos, disciplina de Software para Persistência de Dados, Grupo 6. [Repositório oficial](https://github.com/SPD-ES-2026-2/grupo6).

## 2. Resumo executivo

A primeira entrega implementa o atendimento interno com JavaFX e SQLite e a abertura e consulta de solicitações com uma API REST e MongoDB. Os módulos operam de forma independente. A suíte completa aprovou 97 casos de teste, e a regressão gráfica confirmou o atendimento até a entrega e a recuperação do histórico.

## 3. Problema e solução proposta

A assistência técnica precisa relacionar cadastros, equipamentos, ordens, diagnóstico e reparos para reconstruir o que ocorreu e quanto foi cobrado. O SATE organiza esses dados, conserva os valores contratados e disponibiliza duas formas de acesso. O [planejamento](02-planejamento.md) apresenta objetivos, tecnologias e etapas.

## 4. Arquitetura

![Diagrama dos componentes ORM, ODM e da integração planejada](diagramas/diagrama-componentes.svg)

| Estado | Componentes |
| --- | --- |
| **Implementados** | Desktop MVC com JavaFX, ORMLite e SQLite. API REST em Spring Boot com Spring Data MongoDB, MongoDB e Swagger. |
| **Planejados** | Integrador, produtores e consumidores de eventos Redis Pub/Sub e transformação entre os modelos. |

O Desktop concentra a execução técnica. A API cria cadastros e solicitações e consulta a composição já persistida. [Modelagem de componentes e sequências](04-modelagem.md).

## 5. Funcionalidades implementadas

| Requisitos | Entrega |
| --- | --- |
| RF01–RF04 | CRUD de clientes, equipamentos, técnicos e serviços no Desktop. |
| RF05–RF10 | Abertura e execução do atendimento, técnico, diagnóstico, itens, total e situação. |
| RF11–RF12 | Histórico do equipamento e consultas de ordens por cliente, técnico ou situação. |
| RF13–RF15 | Cadastro e consulta de clientes e equipamentos, abertura de solicitações por HTTP. |
| RF16–RF20 | Consulta de ordem, situação, diagnóstico, serviços realizados, valor e histórico por HTTP. |

[Matriz de rastreabilidade](09-matriz-rastreabilidade.md).

## 6. Modelagem de dados

As sete entidades são Cliente, Equipamento, Técnico, Serviço, Ordem de Serviço, Diagnóstico e Item de Ordem de Serviço. A ordem pode ter um diagnóstico (1:1 opcional). Cliente e equipamento, equipamento e ordem, e técnico e ordem formam vínculos 1:N. A associação entre ordem e serviço é N:M, materializada pelo item com quantidade e preço histórico.

O SQLite contém sete tabelas. O MongoDB contém cinco coleções e incorpora o diagnóstico e os itens na ordem. Cadastros independentes são referenciados por UUID textual. O UUID é gerado na origem e preservado na persistência. Valores usam `BigDecimal` e duas casas decimais. Datas usam `Instant` UTC com precisão de milissegundos. [Diagrama de classes e modelos de dados](04-modelagem.md).

## 7. Comparação ORM e ODM

| Aspecto | SQLite com ORMLite | MongoDB com Spring Data |
| --- | --- | --- |
| Estrutura | Tabelas normalizadas com carga explícita de referências e composição. | A ordem reúne diagnóstico e itens, e referencia cadastros por UUID. |
| Integridade | Chaves estrangeiras, unicidade e restrições SQL protegem os vínculos. | Índice único protege o CPF. Serviços verificam referências entre coleções. |
| Atomicidade | Uma transação atualiza itens e total e reverte a operação se houver falha. | Uma gravação da ordem é atômica. O ambiente standalone não oferece transação multidocumento. |
| Consultas | DAOs usam parâmetros e chaves relacionais. | Repositórios e índices compostos apoiam filtros e leitura do agregado. |
| Tipos | UUID em texto, dinheiro inteiro em centavos, epoch em milissegundos e estado textual. | UUID em BSON String, dinheiro em Decimal128, BSON Date e estado textual. |
| Exemplo | R$ 172,50 corresponde a 17.250 centavos. | R$ 172,50 corresponde a Decimal128 `172.50`. |

O modelo relacional protege vínculos com restrições do banco. A incorporação favorece a leitura conjunta da ordem no MongoDB, com limites de tamanho e verificações adicionais para referências externas. [Modelo documental e Extended JSON](diagramas/modelo-documental.md).

## 8. Resultados dos testes

| Categoria | Aprovados |
| --- | ---: |
| Desktop | 62 |
| Unitários API | 13 |
| HTTP sem MongoDB real | 12 |
| Integração MongoDB | 7 |
| Ponta a ponta HTTP e MongoDB | 3 |
| **Total distinto** | **97** |

A suíte padrão aprovou 87 testes. A suíte com MongoDB aprovou 97, sem falhas, erros ou ignorados. [Comandos, inventário e regressões](10-relatorio-qualidade.md).

## 9. Cobertura de código

| Suíte | Instruções | Linhas | Métodos | Ramificações |
| --- | ---: | ---: | ---: | ---: |
| Desktop | 49,4% | 52,6% | 59,9% | 38,5% |
| API padrão | 54,0% | 61,0% | 57,8% | 34,0% |
| API com MongoDB | 87,9% | 89,4% | 88,8% | 61,7% |

Os números JaCoCo vêm da medição da etapa 11. Aprovação indica que as asserções dos cenários executados passaram. Cobertura quantifica o código percorrido. Os controllers JavaFX foram exercitados pelo roteiro gráfico separado da suíte instrumentada. [Detalhes da medição](10-relatorio-qualidade.md#cobertura-jacoco).

## 10. Evidências

![Histórico após reabrir o Desktop](imagens/historico-regressao-etapa11.png)

- Desktop em execução, [clientes](imagens/02-clientes.png), [ordens](imagens/06-ordens.png), [diagnóstico](imagens/08-diagnostico.png), [orçamento](imagens/09-orcamento.png) e histórico acima.
- [Swagger com operações](imagens/swagger-ui-etapa10.png), [exemplos HTTP](exemplos-api.http) e [respostas observadas e BSON](imagens/validacao-api-etapa10.md).
- [Testes e cobertura](10-relatorio-qualidade.md) e [execuções da CI na main](https://github.com/SPD-ES-2026-2/grupo6/actions/workflows/ci.yml?query=branch%3Amain).

## 11. Progresso da implementação

Os dois módulos principais estão funcionais. São 20 de 27 requisitos funcionais implementados, **74,07% por contagem de requisitos**. Esse indicador tem como denominador os requisitos e independe do esforço de cada atividade. Sete requisitos pertencem à integração.

## 12. Limitações

SQLite e MongoDB mantêm dados independentes nesta entrega. A API é destinada ao uso local e acadêmico com dados fictícios, sem autenticação e autorização de usuários finais. O MongoDB standalone oferece atomicidade por documento e não fornece chaves estrangeiras ou transações multidocumento. A aprovação do orçamento registra a autorização informada pelo atendente, sem trilha independente de auditoria. Não houve medição de responsividade em grandes volumes no JavaFX. As ramificações dos filtros de cliente e catálogo têm cobertura limitada, e as validações de usabilidade e privacidade são parciais. [Relatório de qualidade](10-relatorio-qualidade.md).

## 13. Planejamento da segunda entrega

A segunda entrega prevê Redis Pub/Sub com Lettuce, modelo canônico, publicadores e consumidores, transformação entre modelos e sincronização. O desenho prevê preservar o UUID de origem, processar eventos de forma idempotente, evitar ciclos de republicação e reconciliar divergências. A entrega por Pub/Sub e a janela entre persistência e publicação exigem validação de recuperação. [Sequência e política de autoridade](04-modelagem.md).

## 14. Conclusão

A primeira entrega disponibiliza atendimento interno, acesso REST e persistência verificável nos dois bancos. A documentação, os testes e o desenho da autoridade de escrita estabelecem a base para a próxima entrega. [Roteiro de demonstração](12-roteiro-demonstracao.md).
