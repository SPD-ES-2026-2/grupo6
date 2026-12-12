package br.ufg.sate.integrador;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Contratos compartilhados entre os modelos de persistência. */
public final class Canonico {

    private Canonico() {}

    public sealed interface Entidade permits Cliente, Equipamento, Tecnico, Servico, Ordem {
        UUID id();
    }

    public record Cliente(UUID id, String nome, String cpf, String telefone, String email) implements Entidade {}
    public record Equipamento(UUID id, String tipo, String marca, String modelo, String numeroSerie,
                              UUID clienteId) implements Entidade {}
    public record Tecnico(UUID id, String nome, String especialidade, String telefone,
                          String email) implements Entidade {}
    public record Servico(UUID id, String nome, String descricao, BigDecimal valorBase) implements Entidade {}
    public record Diagnostico(UUID id, String descricao, Instant dataDiagnostico) {}
    public record Item(UUID id, UUID servicoId, int quantidade, BigDecimal valorUnitario) {}
    public record Ordem(UUID id, UUID equipamentoId, UUID tecnicoId, Instant dataAbertura, Instant dataConclusao,
                        String descricaoProblema, Estado status, BigDecimal valorTotal,
                        Diagnostico diagnostico, List<Item> itens) implements Entidade {
        public Ordem {
            itens = List.copyOf(itens);
        }
    }

    public enum Estado {
        ABERTA, EM_DIAGNOSTICO, AGUARDANDO_APROVACAO, EM_MANUTENCAO, CONCLUIDA, ENTREGUE, CANCELADA
    }
}
