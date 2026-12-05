package br.ufg.sate.api.config;

import com.mongodb.MongoTimeoutException;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MongoPingHealthIndicatorTest {

    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final MongoPingHealthIndicator indicator = new MongoPingHealthIndicator(mongo);

    @Test
    void reportsUpAfterPingSucceeds() {
        when(mongo.executeCommand(new Document("ping", 1))).thenReturn(new Document("ok", 1.0));

        assertThat(indicator.health()).isEqualTo(Health.up().build());
    }

    @Test
    void reportsDownWithoutIncludingExceptionDetails() {
        when(mongo.executeCommand(new Document("ping", 1))).thenThrow(new MongoTimeoutException("timeout"));

        assertThat(indicator.health()).isEqualTo(Health.down().build());
    }
}
