# Integrador SATE

O módulo usa Java 21, Apache Camel 4.18.0, Lettuce 6.8.2.RELEASE, Jackson 2.19.4 e Redis 7.4.7. O tutorial `integrador-redis2` orientou o uso de rotas `direct:`, processadores e modelo canônico. O integrador original orientou a publicação via Lettuce. O SATE mantém canais de comandos separados e usa UUIDs globais em lugar de uma tabela de conversão de identificadores. [Tutorial integrador-redis2](https://github.com/marceloakira/tutorials/tree/main/integrador-redis2) · [Tutorial integrador-redis](https://github.com/marceloakira/tutorials/tree/main/integrador-redis).

## Executar

Preencha as variáveis exigidas no Compose conforme `.env.example` e escolha uma senha Redis local. Inicie `docker compose up -d --wait redis`. Configure `SATE_REDIS_URI` no ambiente do processo. A URI autenticada usa a forma `redis://:<senha-codificada>@127.0.0.1:6379`. A porta do host é configurável por `SATE_REDIS_PORT`. Execute `mvn -pl integrador exec:java`. Encerre com Ctrl+C e pare o serviço com `docker compose stop redis`.

## Canais e processamento

| Canal no prefixo padrão | Uso |
| --- | --- |
| `sate:desktop:events`, `sate:api:events` | Eventos originais das aplicações |
| `sate:desktop:commands`, `sate:api:commands` | Comandos de réplica encaminhados pela rota oposta |
| `sate:integration:ack` | Confirmação `APLICADO` ou `REJEITADO` pelo destino |
| `sate:integration:errors` | Rejeições e tentativas esgotadas |

`SATE_REDIS_PREFIX` separa os nomes dos canais e das chaves auxiliares. O Lettuce mantém conexões distintas para comandos e assinatura. O callback entrega o trabalho a uma fila limitada para evitar bloquear a thread de comunicação. As rotas `desktop-para-api` e `api-para-desktop` usam a origem do canal, desserializam e validam o evento, transformam o conteúdo num dos registros de `Canonico` e encaminham ao canal oposto. O integrador escuta eventos e confirmações.

O [exemplo de evento](exemplos/integracao-cliente-v1.json) demonstra `eventId`, `entityId`, `entityType`, `operation`, `source`, `occurredAt`, `schemaVersion`, `revision` e `payload`. `correlationId` é opcional. A revisão é inteira positiva. O comando contém o destino, o envelope e os dados canônicos. Exclusões carregam payload nulo. Diagnóstico e itens integram a ordem. Valores usam BigDecimal e instantes UTC em milissegundos.

## Confirmação e limites

Ao receber um evento válido, o processo guarda o comando em um hash de pendências por destino e publica no Pub/Sub. A recuperação faz até dez tentativas, com varreduras a cada 15 segundos. Uma confirmação JSON com `eventId`, `destino` e `resultado` retira o comando da fila e guarda o resultado terminal. A deduplicação na fila utiliza `eventId` por destino. O Redis usa AOF e volume nomeado. O ambiente é local e os canais e chaves devem ser acessíveis apenas aos componentes autorizados.

Pub/Sub pode perder mensagens antes de o integrador recebê-las. Uma publicação não comprova a persistência na outra aplicação. A proteção contra revisões obsoletas e a verificação da autoridade por UUID precisam ocorrer no destino. Para completar a integração são necessários os adaptadores de origem e destino, a outbox das aplicações e a reconciliação baseada nos bancos de origem. As chaves auxiliares do Redis não substituem essas garantias. [Documentação Pub/Sub](https://redis.io/docs/latest/develop/pubsub/) · [Lettuce Pub/Sub](https://redis.github.io/lettuce/user-guide/pubsub/) · [Camel Direct](https://camel.apache.org/components/4.18.x/direct-component.html).

## Testes

`mvn -pl integrador -am test` verifica os dois sentidos e rejeições sem serviço externo. `mvn -pl integrador -am -Pintegration-it verify` usa `SATE_REDIS_TEST_URI` e prefixo exclusivo para verificar PING, assinatura, publicação e comandos pendentes em Redis real.
