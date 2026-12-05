package br.ufg.sate.api;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("mongo-it")
@ContextConfiguration(initializers = IsolamentoMongoIT.class)
class MongoConnectivityIT {

    @Autowired
    private MongoTemplate mongo;

    @Autowired
    private MockMvc mvc;

    @Test
    void pingsIsolatedMongoAndReportsHealthy() throws Exception {
        assertThat(mongo.getDb().getName()).startsWith("sate_test_");
        Document result = mongo.executeCommand(new Document("ping", 1));
        assertThat(result.getDouble("ok")).isEqualTo(1.0);

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
