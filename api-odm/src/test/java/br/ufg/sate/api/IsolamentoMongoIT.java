package br.ufg.sate.api;

import com.mongodb.ConnectionString;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

/** Impede que o contexto de teste crie índices ou escreva no banco de desenvolvimento. */
public class IsolamentoMongoIT implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        String database;
        try {
            String uri = context.getEnvironment().getRequiredProperty("spring.data.mongodb.uri");
            String uriDatabase = new ConnectionString(uri).getDatabase();
            database = context.getEnvironment().getProperty("spring.data.mongodb.database", uriDatabase);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new IllegalStateException("Configure uma URI MongoDB válida para a suíte de integração.");
        }
        if (database == null || !database.startsWith("sate_test_")) {
            throw new IllegalStateException("A integração exige um banco com prefixo sate_test_.");
        }
    }
}
