package br.ufg.sate.api;

import br.ufg.sate.api.repository.*;
import com.mongodb.MongoTimeoutException;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@MockitoBean(types = {ClienteRepository.class, EquipamentoRepository.class, OrdemServicoRepository.class,
        TecnicoRepository.class, ServicoRepository.class})
class ApiContextTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MongoTemplate mongo;

    @Test
    void returnsApiIdentityAsJson() throws Exception {
        mvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.name").value("SATE"))
                .andExpect(jsonPath("$.version").value("0.1.0"))
                .andExpect(jsonPath("$.module").value("api-odm"))
                .andExpect(jsonPath("$.status").value("RUNNING"));
    }

    @Test
    void documentsTheExistingEndpoint() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("SATE — API REST"))
                .andExpect(jsonPath("$.paths['/api/v1/status'].get").exists());
    }

    @Test
    void documentaCriacaoLeituraEOperacoesReservadasAoDesktop() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/clientes'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/clientes'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/ordens-servico/{id}/orcamento'].get.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/ordens-servico/{id}'].put").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/equipamentos/{id}'].delete").doesNotExist());
    }

    @Test
    void servesSwaggerUi() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"));
    }

    @Test
    void failsReadinessWhenMongoCannotBeReachedWithoutDisclosingDetails() throws Exception {
        when(mongo.executeCommand(any(Document.class))).thenThrow(new MongoTimeoutException("test failure"));

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().json("""
                        {"status":"DOWN"}
                        """, org.springframework.test.json.JsonCompareMode.STRICT));
        mvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    }
}
