# Segunda entrega do SATE

## Identificação e objetivo

O Sistema de Assistência Técnica de Equipamentos é o projeto do Grupo 6 da disciplina Software para Persistência de Dados. Davi Duarte Neco é o único integrante. O sistema organiza o atendimento desde o cadastro até a entrega e demonstra como manter a semântica dos dados ao trocar registros entre persistência relacional e documental.

## Arquitetura

O Desktop usa JavaFX, MVC, ORMLite e SQLite. A API usa Spring Boot, Spring Data MongoDB e MongoDB. O integrador usa Apache Camel e Lettuce sobre Redis Pub/Sub. Os campos monetários usam centavos no SQLite e Decimal128 no MongoDB. Datas preservam UTC com precisão de milissegundos. UUIDs permanecem iguais nos dois bancos. O SQLite mantém diagnóstico e itens em tabelas relacionadas, e o MongoDB os incorpora à ordem. [Modelagem](04-modelagem.md) · [Fluxo de eventos](diagramas/fluxo-eventos.svg).

## Autoridade e sincronização

Clientes e equipamentos pertencem à origem do cadastro. Técnicos, catálogo e evolução técnica das ordens pertencem ao Desktop. Uma ordem aberta pela API preserva a identificação, a data de abertura e o equipamento ao chegar ao SQLite. Em seguida, o Desktop publica snapshots com diagnóstico, itens, preços históricos, total e situação. Uma atualização de catálogo não altera o preço histórico da ordem.

A outbox é transacional com a gravação no SQLite. Para técnicos, serviços, equipamentos e ordens, o SQLite guarda uma revisão pendente e monta o snapshot mais recente já confirmado pelo banco local. A API grava a pendência de criação junto ao documento. O integrador guarda comandos pendentes e os reenvia por Pub/Sub. Os consumidores confirmam depois da gravação, rejeitam conflitos de autoridade e verificam revisões. Um evento antigo de um cadastro excluído no MongoDB encontra um tombstone. [Protocolo, canais e rotas](13-integrador.md).

## Instalação e execução

Instale JDK 21, Maven 3.9 e Docker com Compose. Crie a configuração local a partir de `.env.example`, substitua os valores fictícios e mantenha as credenciais fora do Git. As URIs precisam usar as senhas codificadas para URI quando contiverem caracteres reservados. [Configuração do MongoDB](08-guia-api-rest.md#executar-em-desenvolvimento) · [Configuração do Redis](13-integrador.md#executar).

```powershell
docker compose up -d --wait mongodb redis
mvn install -DskipTests
```

Defina `SATE_REDIS_URI` e um mesmo `SATE_REDIS_PREFIX` nos três terminais. Defina `SATE_MONGODB_URI` no terminal da API. Inicie um processo em cada terminal na raiz:

```powershell
mvn -pl integrador exec:java
java -jar api-odm/target/sate-api-odm-0.1.0.jar
mvn -pl desktop-orm javafx:run
```

Abra o Swagger em `http://127.0.0.1:8080/swagger-ui/index.html`. Para testar com dados isolados, configure os endereços de teste e use os comandos da [suíte de integração](14-integracao-clientes.md#teste-de-ponta-a-ponta). Feche as aplicações antes de parar os serviços com `docker compose stop mongodb redis`.

## Recuperação e limitações

A confirmação do destino é distinta do encaminhamento. Se o Redis ou o integrador estiver indisponível, a pendência continua na origem. O roteador limita os reenvios. Uma dependência ausente temporariamente deixa o evento sem confirmação para nova tentativa. Conflitos de autoridade e de integridade exigem análise.

A opção `SATE_RECONCILIAR=true` em uma inicialização repõe snapshots concluídos ou esgotados com novo identificador de evento e mesma revisão. Os conflitos permanentes permanecem registrados. A aplicação não usa timestamps como critério de precedência. A estratégia não compara continuamente os dois bancos.

A proteção de exclusões e novas referências no MongoDB pressupõe uma única instância da API e que as escritas passem pelos serviços do SATE. O MongoDB standalone não fornece transações multidocumento. O tombstone é persistido antes da exclusão física e impede a recriação pelo integrador. A API pública oferece cadastro e leitura. As alterações e exclusões disseminadas nesta entrega são iniciadas no Desktop conforme sua autoridade. O projeto destina-se ao ambiente local de ensino e a dados fictícios.

## Evidências e entrega

A suíte integrada inicia a API e usa os serviços do Desktop, MongoDB, Redis e rotas Camel reais. A execução verifica a persistência em ambos os bancos sem depender de fixtures de atendimento. O teste automatizado comunica-se pelo serviço Desktop, sem interação com a janela JavaFX. [Matriz de rastreabilidade](09-matriz-rastreabilidade.md) · [Roteiro](16-demonstracao-integrada.md) · [Relatório individual](../relatorios/relatorio-individual-davi-neco.md).
