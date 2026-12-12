package br.ufg.sate.integrador;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Objects;

import static br.ufg.sate.integrador.Evento.Operacao.*;
import static br.ufg.sate.integrador.Evento.Tipo.*;

/** Valida tipos, formato monetário e regras de roteamento do protocolo. */
public final class ContratoEventos {

    private final ObjectMapper json = JsonMapper.builder().addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT).build();

    public Evento ler(String mensagem) throws JsonProcessingException {
        if (mensagem == null || mensagem.length() > 262_144) {
            throw new IllegalArgumentException("TAMANHO_INVALIDO");
        }
        return json.readValue(mensagem, Evento.class);
    }

    com.fasterxml.jackson.databind.JsonNode payload(Canonico.Entidade entidade) {
        return json.valueToTree(entidade);
    }

    public String escrever(Object objeto) throws JsonProcessingException {
        return json.writeValueAsString(objeto);
    }

    public <T> T ler(String mensagem, Class<T> tipo) throws JsonProcessingException {
        return json.readValue(mensagem, tipo);
    }

    public Canonico.Entidade validar(Evento evento, Evento.Origem canal) throws JsonProcessingException {
        exigir(evento != null && evento.eventId() != null && evento.entityId() != null
                && evento.entityType() != null && evento.operation() != null && evento.source() == canal
                && evento.schemaVersion() == 1 && evento.revision() > 0, "ENVELOPE_INVALIDO");
        instante(evento.occurredAt());
        var tipo = evento.entityType();
        var operacao = evento.operation();
        exigir(tipo != ORDEM || operacao != DELETE, "OPERACAO_NAO_AUTORIZADA");
        if (canal == Evento.Origem.API) {
            exigir(tipo == CLIENTE || tipo == EQUIPAMENTO || (tipo == ORDEM && operacao == CREATE),
                    "ORIGEM_NAO_AUTORIZADA");
        }
        if (operacao == DELETE) {
            exigir(evento.payload() == null || evento.payload().isNull(), "PAYLOAD_NAO_PERMITIDO");
            return null;
        }
        exigir(evento.payload() != null && evento.payload().isObject(), "PAYLOAD_INVALIDO");
        var entidade = json.treeToValue(evento.payload(), tipo.contrato());
        exigir(Objects.equals(entidade.id(), evento.entityId()), "IDENTIDADE_DIVERGENTE");
        switch (entidade) {
            case Canonico.Cliente c -> {
                texto(c.nome(), c.cpf(), c.telefone(), c.email());
                exigir(c.cpf().matches("[0-9]{11}"), "CPF_INVALIDO");
            }
            case Canonico.Equipamento e -> {
                texto(e.tipo(), e.marca(), e.modelo(), e.numeroSerie());
                exigir(e.clienteId() != null, "REFERENCIA_INVALIDA");
            }
            case Canonico.Tecnico t -> texto(t.nome(), t.especialidade(), t.telefone(), t.email());
            case Canonico.Servico s -> {
                texto(s.nome(), s.descricao());
                dinheiro(s.valorBase());
            }
            case Canonico.Ordem o -> {
                validarOrdem(o);
                if (canal == Evento.Origem.API) {
                    exigir(o.status() == Canonico.Estado.ABERTA && o.tecnicoId() == null
                            && o.diagnostico() == null && o.dataConclusao() == null
                            && o.itens().isEmpty(), "ORDEM_API_NAO_INICIAL");
                }
            }
        }
        return entidade;
    }

    private static void validarOrdem(Canonico.Ordem ordem) {
        exigir(ordem.equipamentoId() != null && ordem.status() != null, "ORDEM_INVALIDA");
        texto(ordem.descricaoProblema());
        instante(ordem.dataAbertura());
        if (ordem.dataConclusao() != null) {
            instante(ordem.dataConclusao());
            exigir(!ordem.dataConclusao().isBefore(ordem.dataAbertura()), "DATA_INVALIDA");
        }
        if (ordem.diagnostico() != null) {
            exigir(ordem.diagnostico().id() != null, "IDENTIDADE_INVALIDA");
            instante(ordem.diagnostico().dataDiagnostico());
            texto(ordem.diagnostico().descricao());
        }
        var ids = new HashSet<java.util.UUID>();
        BigDecimal total = BigDecimal.ZERO;
        for (var item : ordem.itens()) {
            exigir(item.id() != null && ids.add(item.id()) && item.servicoId() != null
                    && item.quantidade() > 0, "ITEM_INVALIDO");
            dinheiro(item.valorUnitario());
            total = total.add(item.valorUnitario().multiply(BigDecimal.valueOf(item.quantidade())));
        }
        dinheiro(ordem.valorTotal());
        exigir(total.compareTo(ordem.valorTotal()) == 0, "TOTAL_DIVERGENTE");
    }

    private static void texto(String... valores) {
        for (String valor : valores) {
            exigir(valor != null && !valor.isBlank(), "TEXTO_OBRIGATORIO");
        }
    }

    private static void dinheiro(BigDecimal valor) {
        exigir(valor != null && valor.signum() >= 0
                && valor.stripTrailingZeros().scale() <= 2, "VALOR_INVALIDO");
        try {
            valor.movePointRight(2).longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("VALOR_FORA_DO_INTERVALO");
        }
    }

    private static void instante(Instant valor) {
        exigir(valor != null && valor.equals(valor.truncatedTo(ChronoUnit.MILLIS)), "INSTANTE_INVALIDO");
    }

    private static void exigir(boolean condicao, String categoria) {
        if (!condicao) {
            throw new IllegalArgumentException(categoria);
        }
    }
}
