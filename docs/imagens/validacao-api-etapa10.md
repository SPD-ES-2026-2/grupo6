# Validação da API na etapa 10

Execução em 5 de dezembro de 2026 com Java 21, Maven 3.9.16, Spring Boot 3.5.16 e MongoDB 8.0.38. O Compose utilizou o banco isolado `sate_test_etapa10` na porta 27018. Os dados são fictícios.

## Fluxo HTTP real

| Operação | HTTP | Resultado observado |
| --- | --- | --- |
| Saúde do Actuator | 200 | `{"status":"UP"}` |
| Cadastro de cliente | 201 | UUID `8242cd94-e3fb-4f99-9a36-ff81e225571a`. A consulta direta e o filtro por CPF e nome retornaram o mesmo cadastro. |
| Cadastro de equipamento | 201 | UUID `e3a8fefb-1174-4a5b-bf5a-9427964123c0`, encontrado pelo proprietário e número de série. |
| Abertura da solicitação | 201 | UUID `65f7251a-c5eb-4073-8908-3f542b849574`, situação ABERTA, total 0,00 e itens vazios. |
| Diagnóstico e orçamento da ordem recém-aberta | 204 | Ausentes. |
| Histórico do equipamento | 200 | Contém a solicitação recém-aberta. |
| Consulta com UUID inválido | 400 | `Informe um UUID no formato canônico.` |
| Cadastro com CPF repetido | 409 | `O cadastro viola uma restrição de unicidade.` |
| DELETE do equipamento | 405 | Exclusão não exposta pela API. |
| OpenAPI e Swagger UI | 200 | OpenAPI 3.1.0, 16 caminhos, seis tags. |

O processo `spring-boot:run` criou a solicitação. Após encerrá-lo, `java -jar api-odm/target/sate-api-odm-0.1.0.jar` iniciou e recuperou o mesmo registro com HTTP 200. Trecho da resposta, com campos opcionais apresentados para demonstrar a abertura:

```json
{
  "id": "65f7251a-c5eb-4073-8908-3f542b849574",
  "equipamentoId": "e3a8fefb-1174-4a5b-bf5a-9427964123c0",
  "tecnicoId": null,
  "dataAbertura": "2026-12-05T20:24:05.585Z",
  "status": "ABERTA",
  "valorTotal": 0.00,
  "diagnostico": null,
  "itens": []
}
```

A inspeção com `mongosh` retornou `string` para `_id`, `equipamentoId` e `status`, `date` para `dataAbertura` e `decimal` para `valorTotal`. Os testes também conferiram o Decimal128 no preço de serviço e nos preços históricos dos itens, os campos `id` incorporados e os índices no catálogo do MongoDB.

A fixture `b58fefc3-e20c-4996-934e-e03227b42ede` retornou HTTP 200 no diagnóstico com descrição “Acúmulo de resíduos”, nos itens com subtotais 160,00 e 12,50 e no orçamento com total 172,50. Técnicos e catálogo retornaram HTTP 200 a partir do banco isolado.

A [captura real do Swagger UI](swagger-ui-etapa10.png) mostra as rotas publicadas. Consulte as [requisições executáveis](../exemplos-api.http) e os [resultados do Maven](../06-testes.md#etapa-10--odm-e-endpoints-rest).
