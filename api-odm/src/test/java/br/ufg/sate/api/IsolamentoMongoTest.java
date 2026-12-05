package br.ufg.sate.api;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class IsolamentoMongoTest {

    @Test
    void aceitaBancoExclusivoDaSuite() {
        try (var contexto = new GenericApplicationContext()) {
            contexto.setEnvironment(new MockEnvironment().withProperty("spring.data.mongodb.uri",
                    "mongodb://127.0.0.1:27018/sate_test_exclusivo"));
            assertThatCode(() -> new IsolamentoMongoIT().initialize(contexto)).doesNotThrowAnyException();
        }
    }

    @Test
    void rejeitaBancoDeDesenvolvimentoInclusiveQuandoSobrescreveAUri() {
        try (var contexto = new GenericApplicationContext()) {
            var ambiente = new MockEnvironment().withProperty("spring.data.mongodb.uri",
                    "mongodb://127.0.0.1:27018/sate");
            contexto.setEnvironment(ambiente);
            assertThatIllegalStateException().isThrownBy(() -> new IsolamentoMongoIT().initialize(contexto));

            ambiente.setProperty("spring.data.mongodb.uri", "mongodb://127.0.0.1:27018/sate_test_exclusivo");
            ambiente.setProperty("spring.data.mongodb.database", "sate");
            assertThatIllegalStateException().isThrownBy(() -> new IsolamentoMongoIT().initialize(contexto));
        }
    }
}
