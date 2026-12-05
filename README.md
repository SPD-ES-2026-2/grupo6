# SATE — Sistema de Assistência Técnica de Equipamentos

[![Validação Maven](https://github.com/SPD-ES-2026-2/grupo6/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/SPD-ES-2026-2/grupo6/actions/workflows/ci.yml)

Projeto acadêmico do Grupo 6 da disciplina de Software para Persistência de Dados, no curso de Engenharia de Software.

Registros dispersos dificultam reconstruir o andamento de reparos, localizar o histórico de um equipamento e conferir os valores cobrados. O SATE organiza o atendimento desde a entrada até a entrega e demonstra, no mesmo domínio, persistência relacional e documental.

## Funcionalidades e arquitetura

| Parte | Escopo | Tecnologias |
| --- | --- | --- |
| `desktop-orm/` | Cadastros, diagnóstico, orçamento, aprovação, manutenção e histórico (RF01–RF12) | JavaFX, MVC, ORMLite e SQLite |
| `api-odm/` | Cadastro e consulta, abertura de solicitações e leitura da situação e do histórico (RF13–RF20) | Spring Boot, Spring Web, Spring Data MongoDB, Jackson e OpenAPI |
| `integrador/` | Planejamento dos eventos de sincronização para a segunda entrega (RF21–RF27) | Redis Pub/Sub e Lettuce, previstos |
| `docs/` e `relatorios/` | Documentação acadêmica, diagramas, demonstração, testes e relatórios individuais | Markdown, PlantUML e JavaDoc |
| `pom.xml`, `compose.yaml` e `.github/workflows/` | Build, MongoDB local e validação automatizada | Java 21, Maven, Docker Compose e GitHub Actions |

[Diagrama de componentes e decisões de persistência](docs/04-modelagem.md).

## Instalação e execução

Use Java 21 e Maven 3.9.x. Obtenha a pasta pelo arquivo da entrega ou clone o repositório oficial e entre em `grupo6`. O Desktop exige uma sessão gráfica. Para a API com persistência real use Docker Engine com Compose v2 ou compatível.

```powershell
mvn clean package
mvn -pl desktop-orm javafx:run
```

O Desktop inicializa o SQLite ao abrir. O [guia Desktop](docs/07-guia-usuario-desktop.md) mostra como escolher um arquivo de demonstração e reabrir o atendimento com o mesmo histórico.

Para a API, copie `.env.example` para `.env`, substitua os valores fictícios por credenciais locais e configure `SATE_MONGODB_URI` de acordo com o [guia REST](docs/08-guia-api-rest.md).

```powershell
docker compose config --quiet
docker compose up -d --wait mongodb
mvn -pl api-odm spring-boot:run
```

Com a API em execução, abra [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) ou execute os [exemplos HTTP](docs/exemplos-api.http). Use o guia para encerrar o serviço preservando o volume.

## Testes e documentação

`mvn clean test` executa a suíte padrão sem Docker. `mvn -Pmongo-it clean verify` acrescenta o MongoDB real e exige uma URI de teste isolada. Há 97 testes distintos. O [relatório de qualidade](docs/10-relatorio-qualidade.md) discrimina a cobertura JaCoCo e as regressões.

- [Primeira entrega consolidada](docs/11-primeira-entrega.md) e [roteiro de demonstração](docs/12-roteiro-demonstracao.md)
- [Introdução](docs/01-introducao.md), [planejamento](docs/02-planejamento.md) e [divisão de tarefas](docs/03-divisao-tarefas.md)
- [Modelagem](docs/04-modelagem.md), [documentação de código](docs/05-documentacao-codigo.md) e [testes](docs/06-testes.md)
- [Requisitos](docs/requisitos.md), [regras de negócio](docs/regras-de-negocio.md), [escopo](docs/escopo.md) e [matriz de rastreabilidade](docs/09-matriz-rastreabilidade.md)
- [Modelo de relatório individual](relatorios/MODELO_RELATORIO_INDIVIDUAL.md) e [acompanhamento](PROGRESSO.md)

## Situação da entrega

A primeira entrega reúne 20 de 27 requisitos funcionais, **74,07% por contagem de requisitos**. Desktop e API funcionam com bancos independentes. A API destina-se ao uso acadêmico local com dados fictícios e ainda carece de autenticação de usuários finais. A segunda entrega prevê modelo canônico, eventos de sincronização, idempotência e reconciliação. [Escopo e limitações da primeira entrega](docs/11-primeira-entrega.md#12-limitações).
