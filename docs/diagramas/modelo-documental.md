# Modelo documental MongoDB

A API consulta ordens junto com diagnóstico, serviços executados e valor. Por isso, a ordem reúne o diagnóstico opcional em um objeto e seus itens em um array. O diagnóstico herda a associação à ordem que o contém. Cada item tem ID próprio e referencia o serviço por `servicoId`. O preço registrado no item é histórico e permanece estável após alterações no catálogo.

| Coleção | Identidade e vínculos |
| --- | --- |
| `clientes` | `_id` global e CPF normalizado único |
| `equipamentos` | `_id` global e `clienteId` obrigatório |
| `tecnicos` | `_id` global, referenciado pela ordem quando atribuído |
| `servicos` | `_id` global e `valorBase` em Decimal128 |
| `ordens_servico` | `_id` global, `equipamentoId` obrigatório, `tecnicoId` opcional, diagnóstico e itens incorporados |

Cliente, equipamento, técnico e serviço têm identidade independente. A API mantém referências explícitas por UUID para evitar copiar seus cadastros em cada ordem. O vínculo cliente–equipamento e o vínculo equipamento–ordem são 1:N. O objeto `diagnostico` permite o 1:1 opcional. O array `itens` materializa o N:M entre ordens e serviços, pois várias ordens podem conter itens com o mesmo `servicoId`.

## Exemplo fictício

Cada bloco é um documento independente em Extended JSON. UUIDs são strings canônicas persistidas como BSON String, inclusive em `_id`. Campos de data usam BSON Date em UTC, com precisão de milissegundos. O mapeamento Spring Data deve declarar Decimal128 explicitamente para campos `BigDecimal` e configurar a persistência do UUID de domínio como string.

### Clientes

```json
{
  "_id": "10000000-0000-4000-8000-000000000001",
  "nome": "Cliente Exemplo",
  "cpf": "00000000000",
  "telefone": "+55 00 00000-0000",
  "email": "cliente@example.test"
}
```

O CPF e o telefone são marcadores fictícios. O exemplo mostra tipos de dados e vínculos. A validação de cadastro usará dados de teste compatíveis com as regras aplicáveis.

### Equipamentos

```json
{
  "_id": "20000000-0000-4000-8000-000000000001",
  "tipo": "Notebook",
  "marca": "Marca Fictícia",
  "modelo": "Modelo A",
  "numeroSerie": "DEMO-001",
  "clienteId": "10000000-0000-4000-8000-000000000001"
}
```

### Técnicos

```json
{
  "_id": "30000000-0000-4000-8000-000000000001",
  "nome": "Técnico Exemplo",
  "especialidade": "Eletrônica",
  "telefone": "+55 00 00000-0001",
  "email": "tecnico@example.test"
}
```

### Serviços

```json
{
  "_id": "40000000-0000-4000-8000-000000000001",
  "nome": "Limpeza preventiva",
  "descricao": "Limpeza interna e inspeção visual.",
  "valorBase": {"$numberDecimal": "100.00"}
}
```

### Ordens de serviço

```json
{
  "_id": "50000000-0000-4000-8000-000000000001",
  "equipamentoId": "20000000-0000-4000-8000-000000000001",
  "tecnicoId": "30000000-0000-4000-8000-000000000001",
  "dataAbertura": {"$date": "2026-01-12T13:00:00.000Z"},
  "dataConclusao": {"$date": "2026-01-14T15:30:00.000Z"},
  "descricaoProblema": "Aquecimento durante o uso.",
  "status": "CONCLUIDA",
  "valorTotal": {"$numberDecimal": "160.00"},
  "diagnostico": {
    "id": "60000000-0000-4000-8000-000000000001",
    "descricao": "Acúmulo de resíduos nas saídas de ar.",
    "dataDiagnostico": {"$date": "2026-01-13T14:10:00.000Z"}
  },
  "itens": [
    {
      "id": "70000000-0000-4000-8000-000000000001",
      "servicoId": "40000000-0000-4000-8000-000000000001",
      "quantidade": 2,
      "valorUnitario": {"$numberDecimal": "80.00"}
    }
  ]
}
```

O preço contratado de 80,00 por unidade permanece mesmo com o valor de catálogo em 100,00. O total é 160,00. Na abertura, `status` é `ABERTA`, `itens` é vazio, `valorTotal` é zero, e os campos opcionais ainda sem valor ficam ausentes.

## Consultas, índices e integridade

| Coleção | Índice ou restrição | Finalidade |
| --- | --- | --- |
| Todas | `_id` único | Identificar entidade e localizar réplica por UUID |
| `clientes` | `{cpf: 1}` único | Impedir duplicidade de CPF normalizado |
| `equipamentos` | `{clienteId: 1}` | Consultar equipamentos por cliente e verificar vínculos |
| `ordens_servico` | `{equipamentoId: 1, dataAbertura: -1}` | Histórico por equipamento e, via consulta prévia dos equipamentos, por cliente |
| `ordens_servico` | `{tecnicoId: 1, dataAbertura: -1}`, `{status: 1, dataAbertura: -1}` | Filtrar ordens por técnico ou situação |
| `ordens_servico` | `{"itens.servicoId": 1}` multikey | Verificar vínculos históricos ao excluir um serviço |

A unicidade dos IDs dos itens dentro da ordem será verificada pelo serviço. O serviço verifica existência das referências antes da gravação e protege registros vinculados antes de excluir. Como essas verificações atravessam documentos sem FK, as operações concorrentes de criação de vínculos e exclusão precisam de coordenação explícita na implementação. Se a consistência não puder ser garantida, a exclusão física deve ser recusada. A alteração de itens e total é escrita na mesma ordem, com condição sobre o estado vigente para respeitar o bloqueio de ordens entregues.

A incorporação foi escolhida para listas de itens com crescimento limitado pelo atendimento e leitura conjunta. A carga de cada ordem deve ficar abaixo do limite BSON de 16 MiB. Os limites operacionais de tamanho e quantidade de itens serão definidos na implementação e verificados antes da escrita. Se o padrão de acesso mudar e exigir paginação interna, reavaliar a incorporação.

Referências técnicas. [Mapeamento Spring Data MongoDB](https://docs.spring.io/spring-data/mongodb/reference/mongodb/mapping/mapping.html) · [Extended JSON](https://www.mongodb.com/docs/manual/reference/mongodb-extended-json/) · [Limites do MongoDB](https://www.mongodb.com/docs/manual/reference/limits/)
