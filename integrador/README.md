# Integrador do SATE

O processo Camel recebe eventos pelo Redis Pub/Sub, valida o envelope, transforma o conteúdo em registros canônicos e publica comandos no canal do destino. O protocolo e os limites do encaminhamento estão no [guia do integrador](../docs/13-integrador.md).

Com o Redis autenticado em execução, configure `SATE_REDIS_URI` no terminal e execute:

```powershell
mvn -pl integrador -am package
mvn -pl integrador exec:java
```

A suíte padrão roda sem Redis. Para executar o Failsafe, configure `SATE_REDIS_TEST_URI` para um Redis isolado e execute `mvn -pl integrador -am -Pintegration-it verify`.
