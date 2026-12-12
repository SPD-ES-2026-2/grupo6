package br.ufg.sate.integrador;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/** Envelope de versão explícita que transporta uma alteração da origem. */
public record Evento(UUID eventId, UUID entityId, Tipo entityType, Operacao operation, Origem source,
                     Instant occurredAt, int schemaVersion, long revision, UUID correlationId, JsonNode payload) {

    public enum Origem {
        DESKTOP, API;

        public Origem destino() {
            return this == DESKTOP ? API : DESKTOP;
        }
    }

    public enum Operacao { CREATE, UPDATE, DELETE, UPSERT }

    public enum Tipo {
        CLIENTE(Canonico.Cliente.class), EQUIPAMENTO(Canonico.Equipamento.class), TECNICO(Canonico.Tecnico.class),
        SERVICO(Canonico.Servico.class), ORDEM(Canonico.Ordem.class);

        private final Class<? extends Canonico.Entidade> contrato;

        Tipo(Class<? extends Canonico.Entidade> contrato) {
            this.contrato = contrato;
        }

        Class<? extends Canonico.Entidade> contrato() {
            return contrato;
        }
    }
}
