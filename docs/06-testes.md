# Testes

## Validação da etapa 05

Os testes JUnit 5 estão no módulo `desktop-orm` e executam sem iniciar JavaFX, SQLite, MongoDB ou Redis. A inspeção dos metadados usa a API do ORMLite, sem criar tabelas nem abrir conexões. Os totais abaixo vêm dos relatórios XML do Maven Surefire.

| Classe de teste | Executados | Falhas | Erros | Ignorados |
| --- | ---: | ---: | ---: | ---: |
| `ClienteTest` | 4 | 0 | 0 | 0 |
| `DiagnosticoTest` | 2 | 0 | 0 | 0 |
| `EquipamentoTest` | 2 | 0 | 0 | 0 |
| `ItemOrdemServicoTest` | 2 | 0 | 0 | 0 |
| `MapeamentoOrmTest` | 3 | 0 | 0 | 0 |
| `OrdemServicoTest` | 7 | 0 | 0 | 0 |
| `ServicoTest` | 2 | 0 | 0 | 0 |
| `ConversoresTest` | 3 | 0 | 0 | 0 |
| **Total** | **25** | **0** | **0** | **0** |

`mvn clean test`, `mvn -pl desktop-orm -am clean test` e `mvn clean package` passaram com Java 21. Os 25 testes passaram em cada execução. A API ODM ainda não possui testes de aplicação.

## Cobertura e próximos testes

A suíte cobre identidade automática e fornecida, associações, campos obrigatórios, fluxo da ordem, cronologia, preço histórico, total, limites de centavos, precisão temporal e metadados das anotações. O teste de metadados verifica as sete tabelas interpretadas pelo ORMLite, mas não comprova restrições em um banco ativo.

Na etapa de persistência SQLite, verificar esquema, tipos armazenados, integridade referencial, unicidade e transações com uma conexão real. Depois, cobrir CRUD, serviços, persistência MongoDB e contratos REST. A segunda entrega acrescentará cenários de publicação, recepção, sincronização, idempotência e prevenção de ciclos.
