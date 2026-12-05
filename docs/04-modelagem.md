# Modelagem

## Domínio preliminar

Cliente possui equipamentos (1:N). Equipamento possui ordens (1:N). Técnico atende ordens (1:N) e sua atribuição na ordem é inicialmente opcional. Uma OrdemServico tem no máximo um Diagnostico. OrdemServico e Servico se relacionam em N:M por ItemOrdemServico, com quantidade e valor unitário histórico.

## Pendências

- Diagrama de classes com atributos e cardinalidades.
- Diagrama de componentes.
- Diagramas de sequência para inclusão ORM e integração ORM–ODM.
- Diagrama de estados da ordem.
- Decisões sobre atributos, tipos de identificador e representação documental.

Os arquivos PlantUML serão elaborados em [diagramas](diagramas/) na etapa de modelagem.
