# Documentação de código

## Validação disponível

Com JDK 21 e Maven 3.9.x, execute na raiz:

```sh
mvn validate
mvn clean test
mvn dependency:tree
```

## Pendências

- Documentar instalação, configuração dos bancos e execução das aplicações.
- Declarar o plugin JavaFX do `pluginManagement` em `build/plugins` do desktop e configurar `mainClass` quando a classe de entrada existir. Depois, validar `mvn -pl desktop-orm javafx:run`.
- Configurar a execução e o empacotamento Spring Boot após criar a classe de entrada da API.
- Documentar JavaDoc, configuração externa, exemplos de uso e requisições HTTP.
