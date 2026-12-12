# Progresso do SATE

## Etapa 01 — Escopo e requisitos

Escopo preliminar definido para o sistema de assistência técnica. A documentação preserva as responsabilidades dos módulos, as sete entidades e as regras RN01 a RN20. Os enunciados RF01 a RF27 e RNF01 a RNF14 foram incorporados na etapa 03.2.

## Etapa 02 — Ambiente de desenvolvimento

Concluída em 05/12/2026. JDK Temurin 21.0.13.1, Maven 3.9.16 e Git 2.55.0 validados. VS Code preparado com extensões Java e Spring Boot. WSL 3.0.5.0 operou no modo WSL 2, com Docker Desktop 4.94.0, Engine 29.8.2 e Compose 5.5.1. O teste de infraestrutura `docker run --rm hello-world` encerrou com código 0.

## Etapa 03 — Organização do repositório

O repositório oficial é [SPD-ES-2026-2/grupo6](https://github.com/SPD-ES-2026-2/grupo6). A branch `main` é a referência da entrega acadêmica. A organização inicial foi preparada em `chore/estrutura-inicial-sate` a partir de `origin/main`, preservando o commit inicial.

- Maven multimódulo com Java 21 e UTF-8. O desktop usará JavaFX, ORMLite e SQLite. A API usa o BOM do Spring Boot para gerenciar as dependências de Web, MongoDB, validação e testes.
- Integrador reservado para a segunda entrega acadêmica. A modelagem deverá avaliar UUID como identificador global e justificar o uso de referências e documentos incorporados no MongoDB.
- Estrutura, documentação acadêmica e backlog registrados no repositório.
- `mvn validate`, `mvn clean test` e `mvn dependency:tree` concluíram com êxito no reator. Os módulos estão vazios e nenhum teste de aplicação foi executado.
- Etapa 03 concluída em 05/12/2026. A branch `chore/estrutura-inicial-sate` foi publicada e integrada diretamente à `main` por merge `--no-ff` no commit `f4db18d`. Os sete commits originais foram confirmados no histórico da `main` remota, com hashes e autorias preservados.
- Após o merge, `mvn clean test` terminou com `BUILD SUCCESS` no POM raiz e nos dois módulos. O Maven informou que não havia testes para executar.

### Etapa 03.2 — Complementação dos requisitos

Os 27 requisitos funcionais e os 14 requisitos não funcionais fornecidos foram documentados e associados às tarefas do backlog. A tarefa T02 foi atualizada, com responsáveis e prazos a definir.

## Etapa 04 — Modelagem UML

Modelagem validada. A documentação inclui seis diagramas PlantUML com SVG, comparação ORM/ODM, exemplos Extended JSON e rastreabilidade dos requisitos às regras.

- Identificação por UUID global em texto canônico. Dinheiro em centavos inteiros no SQLite e Decimal128 no MongoDB. Instantes UTC com precisão de milissegundos.
- O desenho da segunda entrega especifica autoridades de escrita, eventos idempotentes e limites de entrega do Redis Pub/Sub. A implementação e a estratégia durável de reconciliação ficam para a segunda entrega.
- PlantUML 1.2025.4 sob Java 21 validou a sintaxe e produziu os seis SVGs. Os arquivos foram conferidos quanto à estrutura, conteúdo e legibilidade.
- `mvn clean test` concluiu com êxito nos dois módulos e no POM raiz. Nenhum teste de aplicação foi executado.

## Etapa 05 — Entidades ORM

As sete entidades e o enumerador foram implementados no módulo Desktop, com UUID global, campos persistentes, referências por ID e regras de domínio. ORMLite 6.1 usa UUID e enum textual nativos e persisters próprios para centavos e instantes em milissegundos. A ordem lida pelo ORM requer carga explícita da composição.

Validação em Java 21 com `mvn clean test`, `mvn -pl desktop-orm -am clean test` e `mvn clean package`. Os relatórios Surefire registraram 25 testes aprovados, zero falhas, zero erros e zero ignorados. A cobertura inclui metadados ORM, sem conexão SQLite.

## Etapa 06 — Persistência SQLite

Persistência SQLite implementada. O gerenciador reutiliza uma conexão por instância. O esquema SQL v1 cria sete tabelas estritas, declara restrições e índices e preserva arquivos existentes em reaberturas. O banco de desenvolvimento padrão é `data/sate.db`.

Os sete DAOs implementam CRUD e consultas previstas, com carga explícita da composição da ordem. Alterações de itens e total compartilham a transação e preservam o preço histórico.

Os relatórios Surefire registraram 25 testes unitários e 20 testes de integração SQLite aprovados, sem falhas, erros ou ignorados. `mvn clean test`, `mvn -pl desktop-orm -am clean test` e `mvn clean package` passaram com Java 21.

## Etapa 07 — Camada de serviços

Camada de serviços do Desktop implementada para RF01 a RF12, com cadastros, atendimento e histórico. A aprovação compara o orçamento apresentado à composição persistida e inicia a manutenção. A integração futura poderá publicar alterações somente após a confirmação da transação externa.

O cenário completo chegou a ENTREGUE em SQLite temporário. Após reabrir o banco, estavam presentes o diagnóstico, dois itens, os preços históricos e o total de R$ 101,00. As três validações Maven com Java 21 passaram, com 57 testes aprovados por execução. São 25 unitários de domínio e mapeamento, 20 de integração SQLite, quatro unitários dos serviços e oito de integração dos serviços.

## Etapa 08 — Interface JavaFX

Interface JavaFX implementada para RF01 a RF12. A janela usa FXML, CSS, uma fonte SQLite e os serviços da etapa anterior. Aprovação utiliza a composição exibida e exige nova apresentação após alterações.

O plugin Maven abriu a janela com um banco temporário. A inspeção direta verificou o painel e a navegação até Clientes. O roteiro gráfico optativo executou os formulários até a entrega, reabriu o banco com histórico e total de R$ 101,00 e produziu dez capturas reais com dados fictícios. Os 62 testes Surefire passaram com Java 21.

## Etapa 09 — Configuração da API Spring Boot

Infraestrutura da API implementada e validada em 5 de dezembro de 2026. Spring Boot 3.5.16 executou com Maven e como JAR independente do Desktop. A API oferece identificação, saúde do MongoDB, documento OpenAPI e Swagger UI. O Compose iniciou MongoDB 8.0.38 em loopback, com conta dedicada ao banco sate e volume nomeado preservado.

O Actuator respondeu UP com o MongoDB ativo, DOWN durante a parada e UP após reativação. Java 21 e Maven 3.9.16 executaram as quatro validações previstas. Foram aprovados 62 testes Desktop, seis testes API sem infraestrutura e um teste real com MongoDB isolado. Consulte o [guia de execução](docs/08-guia-api-rest.md) e as [evidências](docs/imagens/validacao-api-etapa09.md).

A entrega acadêmica usa a branch main do [repositório oficial](https://github.com/SPD-ES-2026-2/grupo6).

## Etapa 10 — ODM e endpoints REST

A API implementa RF13 a RF20. O MongoDB usa cinco coleções, com diagnóstico e itens incorporados à ordem. A validação direta do BSON confirmou UUIDs textuais, Decimal128, datas e estados textuais. O índice único de CPF rejeitou duplicidade. O histórico conserva valores unitários mesmo quando o catálogo muda.

A API cria clientes, equipamentos e solicitações e consulta dados técnicos sob autoridade do Desktop. Atualização e exclusão física não são expostas por HTTP nesta entrega. Os bancos SQLite e MongoDB funcionam independentemente. RF21 a RF27 ficam para a entrega de integração.

A validação Maven preservou os 69 testes existentes e chegou a 92 testes distintos aprovados, com oito verificações optativas que usam MongoDB real. A aplicação executou via Maven e via JAR contra um banco isolado, com recuperação da mesma solicitação após reiniciar. Veja os [exemplos HTTP](docs/exemplos-api.http) e o [registro de validação](docs/imagens/validacao-api-etapa10.md).


## Etapa 11 — Consolidação de testes

Foram preservados os 92 testes existentes e acrescentados cinco casos para limites BSON, colisão de UUID, ordenação, OpenAPI e seleção do banco de teste. A suíte completa aprovou 97 casos. A suíte padrão aprovou 87 sem exigir Docker. A regressão em cópia limpa executou o fluxo JavaFX até a entrega e recuperou a solicitação da API após reinício.

O JaCoCo mediu 52,6% de linhas no Desktop, 61,0% na API padrão e 89,4% na API com MongoDB. Os dois jobs da CI passaram na execução inicial da branch. Consulte a [matriz](docs/09-matriz-rastreabilidade.md) e o [relatório de qualidade](docs/10-relatorio-qualidade.md).


## Etapa 12 — Preparação da primeira entrega acadêmica

Preparação técnica concluída. A [primeira entrega](docs/11-primeira-entrega.md) reúne 20 dos 27 requisitos funcionais (74,07% por contagem), os dois módulos, a modelagem e as evidências. A suíte padrão aprovou 87 testes e a completa aprovou 97, sem falhas, erros ou ignorados. JavaDoc foi gerado para os dois módulos.

A [auditoria do histórico](docs/03-divisao-tarefas.md#evidências-verificáveis-de-execução), o [modelo individual](relatorios/MODELO_RELATORIO_INDIVIDUAL.md), o [relatório de Davi Duarte Neco](relatorios/relatorio-individual-davi-neco.md), o [roteiro](docs/12-roteiro-demonstracao.md) e a [sugestão para o fórum](docs/texto-entrega-forum.md) acompanham a documentação.

O relatório individual de Davi Duarte Neco está consolidado. Davi Duarte Neco é o único integrante do Grupo 6 e responde por todas as atividades e contribuições discentes do projeto. A publicação no fórum permanece pendente. A integração pertence à segunda entrega.

## Etapa 13 — Integrador Redis e Camel

O terceiro módulo Maven executa duas rotas Camel com Lettuce. O protocolo usa UUID textual, modelo canônico, validação explícita e canais distintos para eventos, comandos, confirmações e falhas. O teste com Redis autenticado verificou PING, publicação, assinatura, reenvio e confirmação na fila de encaminhamento. A suíte inicial aprovou 87 testes padrão e 97 com MongoDB. A suíte do integrador aprovou dois testes padrão e um teste Redis.

O [guia do integrador](docs/13-integrador.md) descreve os limites de entrega. A sincronização entre aplicações, a idempotência nos destinos, a outbox de origem e a reconciliação pelo estado dos bancos ainda precisam de implementação e validação.

## Etapa 14 — Fluxo de clientes

Os adaptadores de cliente foram conectados às aplicações. A outbox SQLite é transacional e a pendência MongoDB é incorporada ao cliente na criação. O cenário de integração com SQLite, MongoDB, Redis e Camel reais aprovou o cadastro nos dois sentidos, a preservação dos UUIDs, a confirmação de gravação e a recuperação dos clientes após reabrir o SQLite. A [documentação do fluxo](docs/14-integracao-clientes.md) descreve como reproduzir o teste.

A integração das demais entidades, a reconciliação completa, a validação final e o pacote da segunda entrega permanecem pendentes.

### Expansão da integração

Equipamentos, técnicos, catálogo e ordem com diagnóstico e itens passaram a usar os canais existentes. O teste real executou cadastro, solicitação pela API, atendimento pelo serviço Desktop e consulta da ordem entregue, com o mesmo UUID e total de R$ 115,00. Uma exclusão de serviço sem vínculos propagou ao MongoDB, e o reenvio obsoleto encontrou o tombstone. A interface JavaFX pode executar o roteiro, mas o cenário automatizado integrado usa os serviços Desktop.

## Etapa 15 — Consolidação da segunda entrega

A integração do atendimento está na main pelo merge `b51623f`. A suíte combinada aprova 103 testes, com zero falhas, erros ou ignorados. A documentação da [segunda entrega](docs/15-entrega-final.md), o [roteiro integrado](docs/16-demonstracao-integrada.md) e o [texto para o fórum](docs/texto-entrega-final-forum.md) reúnem resultados e limites verificados. A postagem acadêmica fica a cargo do discente.
