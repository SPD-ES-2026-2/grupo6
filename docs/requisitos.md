# Requisitos

A fonte acessível descreve responsabilidades por módulo, mas não associa os enunciados aos identificadores RF01 a RF27 e RNF01 a RNF14. As descrições abaixo consolidam o material disponível. A inclusão da lista numerada e sua rastreabilidade ficam pendentes da fonte original.

## Aplicação desktop ORM

- Cadastrar clientes, equipamentos, técnicos e serviços.
- Acompanhar ordens de serviço, atribuir técnicos e registrar diagnósticos.
- Associar serviços e quantidades, calcular valores e atualizar a situação dos atendimentos.
- Consultar o histórico de manutenção.

## API REST ODM

- Cadastrar e consultar clientes e equipamentos.
- Abrir solicitações de assistência técnica e consultar ordens de serviço.
- Acompanhar a situação, com acesso a diagnósticos, serviços executados, valores e histórico.

## Integrador de entidades

- Publicar e consumir eventos de inclusão, atualização e exclusão.
- Converter e sincronizar entidades entre os modelos ORM e ODM.
- Evitar duplicidades, impedir ciclos de republicação e registrar falhas de integração.

## Requisitos não funcionais conhecidos

- Usar Java, Maven e persistência em SQLite e MongoDB conforme a arquitetura de cada aplicação.
- Organizar responsabilidades em camadas e manter regras de negócio fora da interface e dos controllers.
- Validar dados e relacionamentos na camada de negócio e, quando viável, na persistência.
- Usar configurações externas para informações sensíveis e dados fictícios na demonstração.
- Documentar instalação e execução e validar o sistema por testes automatizados.
- Usar identificadores globais na sincronização e tornar o processamento repetido de eventos idempotente.
