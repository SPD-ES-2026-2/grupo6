# Documentação de código

## Compilação e verificação

Com JDK 21 e Maven 3.9.x, execute na raiz:

```powershell
mvn clean test
mvn -pl desktop-orm -am clean test
mvn clean package
```

O módulo Desktop contém as entidades ORM. O empacotamento produz JARs Maven comuns, pois as classes de entrada das aplicações ainda não foram implementadas.

## Pacotes Java

| Pacote | Conteúdo |
| --- | --- |
| `br.ufg.sate.desktop.model` | `Cliente`, `Equipamento`, `Tecnico`, `OrdemServico`, `Diagnostico`, `Servico`, `ItemOrdemServico`, `StatusOrdemServico` e suporte de identidade compartilhado |
| `br.ufg.sate.desktop.persistence.converter` | `CentavosPersister` e `InstantMillisPersister` |

As entidades declaram `@DatabaseTable` com o nome da tabela e `@DatabaseField` nos campos persistentes. O UUID é atribuído ao criar um registro. Construtores que recebem UUID preservam a identidade fornecida, e construtores sem argumentos permitem a hidratação pelo ORMLite. A igualdade usa classe e identificador, e a representação em texto evita expor dados pessoais ou percorrer referências.

## Associações e representação

| Tipo ou vínculo | Mapeamento |
| --- | --- |
| UUID | `DataType.UUID` nativo do ORMLite. O SQL recebe a forma textual canônica. |
| Estado | `DataType.ENUM_STRING`, persistido por nome. |
| Preço e total | `CentavosPersister` converte `BigDecimal` em centavos do tipo SQL LONG. A faixa vai de zero a 92.233.720.368.547.758,07. Valores com fração de centavo ou fora da faixa são rejeitados. |
| Datas | `InstantMillisPersister` converte `Instant` em milissegundos desde a época Unix. A precisão é normalizada a milissegundos. SQL NULL na conclusão continua nulo e é distinto do instante de época zero. |
| N:1 | `Equipamento` referencia `Cliente`. `OrdemServico` referencia `Equipamento` e, opcionalmente, `Tecnico`. |
| 1:1 opcional | `Diagnostico.ordem_servico_id` é uma referência obrigatória e única. |
| N:M | `ItemOrdemServico` tem referências obrigatórias à ordem e ao serviço, além de quantidade e valor unitário histórico. |

As referências do ORMLite usam `foreign = true`, sem carregamento automático. A ordem nova tem composição vazia. Para uma ordem lida do banco, a futura persistência deve fornecer o conjunto completo de itens e o diagnóstico por `carregarComposicao` antes de operar sobre eles. O método rejeita referências de outra ordem, itens duplicados e divergência entre a soma e o total persistido. A verificação da soma, por si só, não detecta a falta de itens de valor zero. Cabe à consulta carregar a composição integral. Nenhuma coleção reversa gera uma segunda coluna persistente.

## Limites de responsabilidade

| Camada | Validações e responsabilidades |
| --- | --- |
| Entidades | Campos obrigatórios, vínculos com entidades identificadas, CPF com onze dígitos em texto canônico, quantidade positiva, dinheiro exato e não negativo, preço histórico, total calculado, diagnóstico único na composição, fluxo de estados e ordem cronológica da conclusão. O CPF pode ser fornecido com ou sem máscara, mantendo zeros à esquerda. |
| Anotações ORM | Tabelas, colunas, tipos, IDs, referências, nulabilidade e unicidade de CPF e da ordem do diagnóstico. |
| Esquema SQLite, etapa 06 | Criar e verificar as FKs, `CHECK`, índices, unicidade e `PRAGMA foreign_keys` em cada conexão. Anotações de referência não comprovam a fiscalização das FKs pelo SQLite. |
| DAOs e serviços | Consultar as referências, verificar duplicidade entre operações concorrentes, proteger históricos na exclusão, carregar a composição completa e gravar itens e total na mesma transação. O serviço deverá validar a aprovação do orçamento antes de chamar a operação de início de manutenção. |
| Integrador | Preservar UUIDs, respeitar autoridades de escrita e aplicar eventos de forma idempotente. |

A transição para manutenção usa `aprovarOrcamentoEIniciarManutencao`. A conclusão usa `concluir` para registrar a data junto com o estado. A alteração genérica de status não permite omitir essas operações.

## Pendências de execução

- Documentar inicialização do SQLite, configuração e execução das aplicações.
- Declarar o plugin JavaFX em `build/plugins` e definir `mainClass` quando a classe de entrada existir.
- Configurar a execução e o empacotamento Spring Boot após criar a classe de entrada da API.
- Acrescentar exemplos de uso e requisições HTTP.

Referência de configuração do ORM. [Manual do ORMLite 6.1](https://ormlite.com/javadoc/ormlite-core/doc-files/ormlite.html)
