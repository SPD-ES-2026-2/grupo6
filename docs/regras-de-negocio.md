# Regras de negócio

| Código | Regra |
| --- | --- |
| RN01 | Um cliente pode possuir vários equipamentos. |
| RN02 | Um equipamento pertence a exatamente um cliente. |
| RN03 | Um equipamento pode possuir várias ordens ao longo do tempo. |
| RN04 | Toda ordem deve estar associada a um equipamento. |
| RN05 | Uma ordem pode ser aberta sem técnico atribuído. |
| RN06 | Um técnico pode atender várias ordens. |
| RN07 | Uma ordem pode possuir, no máximo, um diagnóstico. |
| RN08 | Uma ordem pode ter vários serviços associados. |
| RN09 | Um mesmo serviço pode constar em várias ordens. |
| RN10 | O total da ordem é a soma de quantidade vezes valor unitário de cada item. |
| RN11 | O valor unitário do item permanece no histórico mesmo quando o preço do catálogo muda. |
| RN12 | Valores monetários devem ser não negativos. |
| RN13 | A quantidade de serviços por item deve ser maior que zero. |
| RN14 | A data de conclusão deve ser igual ou posterior à data de abertura. |
| RN15 | A ordem deve ser aprovada antes do início da manutenção. |
| RN16 | Os serviços de uma ordem entregue ficam bloqueados para alteração. |
| RN17 | Uma ordem cancelada permanece em estado terminal. |
| RN18 | Proteger entidades vinculadas ao histórico contra exclusões indevidas. |
| RN19 | As entidades sincronizadas devem ter identificadores únicos entre os sistemas. |
| RN20 | Reprocessar um evento de integração deve manter um único registro da entidade. |

## Fluxo da ordem

`ABERTA` → `EM_DIAGNOSTICO` → `AGUARDANDO_APROVACAO` → `EM_MANUTENCAO` → `CONCLUIDA` → `ENTREGUE`.

O cancelamento é permitido em `ABERTA`, `EM_DIAGNOSTICO` e `AGUARDANDO_APROVACAO`. A camada de serviços deve restringir as transições e exigir aprovação para iniciar a manutenção.

## Persistência e integração

`ItemOrdemServico` materializa o vínculo N:M entre ordem e serviço e preserva quantidade e valor unitário com `BigDecimal`. A integridade referencial, a unicidade do diagnóstico por ordem e as restrições de domínio devem ser reforçadas na persistência quando possível. O identificador global é um UUID canônico. Sua preservação está validada nas duas bases independentes. A idempotência de eventos será implementada na segunda entrega.
