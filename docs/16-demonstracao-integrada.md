# Demonstração integrada do SATE

1. Inicie MongoDB, Redis, integrador, API e Desktop conforme o [guia da segunda entrega](15-entrega-final.md#instalação-e-execução). Use prefixo de canais e bancos de demonstração isolados.
2. No Desktop, cadastre um técnico, um serviço de R$ 70,00 e outro de R$ 22,50. Confira os catálogos por HTTP com `GET /api/v1/tecnicos` e `GET /api/v1/servicos`.
3. Pela API, cadastre um cliente e seu equipamento, usando os [exemplos HTTP](exemplos-api.http). Abra a solicitação e guarde o UUID do HTTP 201.
4. No Desktop, consulte a ordem pelo mesmo UUID. Atribua o técnico, inicie o diagnóstico, registre “Conector solto”, adicione uma unidade do primeiro serviço e duas do segundo. Apresente e aprove o orçamento, conclua a manutenção e registre a entrega.
5. Consulte `GET /api/v1/ordens-servico/{id}` e seus recursos `diagnostico`, `itens` e `orcamento`. Confira estado `ENTREGUE`, diagnóstico, dois itens e R$ 115,00. Consulte `GET /api/v1/equipamentos/{id}/historico`.
6. Mostre a outbox e as confirmações pelo resultado do teste automatizado. Ao reiniciar o integrador, eventos pendentes voltarão a ser encaminhados. O consumidor só confirma depois de aplicar ou reconhecer uma revisão já persistida.
