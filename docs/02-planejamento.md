# Planejamento

## Objetivo geral

Construir um sistema de assistência técnica que demonstre persistência ORM e ODM, relacionamentos 1:1, 1:N e N:M e sincronização entre aplicações.

## Objetivos específicos

- Gerenciar clientes, equipamentos, técnicos, ordens, diagnósticos e serviços.
- Aplicar o fluxo de atendimento e preservar os valores praticados no histórico.
- Disponibilizar solicitações e consultas por API REST.
- Modelar e testar as regras, a persistência e, na entrega final, a sincronização.

## Arquitetura e ferramentas

O desktop seguirá MVC com JavaFX, ORMLite JDBC e SQLite. A API terá controllers, services, repositories, models e DTOs, com Spring Boot, Spring Data MongoDB e Jackson. A modelagem documental avaliará quais dados incorporar ou referenciar conforme os padrões de acesso e a consistência necessária. O integrador usará Redis e Lettuce com Pub/Sub na entrega final.

O build usará Java 21 e Maven. Git e GitHub apoiarão o versionamento. Markdown, JavaDoc e PlantUML apoiarão a documentação. JUnit 5 e os recursos de teste do Spring apoiarão a validação. Docker Compose será adotado nas etapas de infraestrutura aplicáveis.

## Entregas

1. **Parcial** — organização, UML, desktop ORM, API ODM, testes automatizados, documentação e planejamento da integração. A entrega acadêmica será um ZIP da branch `main`.
2. **Final** — integrador, sincronização, tratamento de falhas e duplicidades, testes de integração e documentação final.

A execução segue o [backlog](03-divisao-tarefas.md). As fronteiras do sistema estão no [escopo](escopo.md).
