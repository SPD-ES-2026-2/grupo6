package br.ufg.sate.api.mapper;

import br.ufg.sate.api.dto.*;
import br.ufg.sate.api.model.*;
import java.util.List;

/** Projeta os dados persistidos nos contratos JSON da API. */
public final class ApiMapper {

    private ApiMapper() {}

    public static ClienteDto cliente(ClienteDocument d) {
        return new ClienteDto(d.id(), d.nome(), d.cpf(), d.telefone(), d.email());
    }

    public static EquipamentoDto equipamento(EquipamentoDocument d) {
        return new EquipamentoDto(d.id(), d.tipo(), d.marca(), d.modelo(), d.numeroSerie(), d.clienteId());
    }

    public static TecnicoDto tecnico(TecnicoDocument d) {
        return new TecnicoDto(d.id(), d.nome(), d.especialidade(), d.telefone(), d.email());
    }

    public static ServicoDto servico(ServicoDocument d) {
        return new ServicoDto(d.id(), d.nome(), d.descricao(), d.valorBase());
    }

    public static DiagnosticoDto diagnostico(DiagnosticoEmbedded d) {
        return new DiagnosticoDto(d.id(), d.descricao(), d.dataDiagnostico());
    }

    public static List<ItemDto> itens(OrdemServicoDocument d) {
        return d.itens().stream()
                .map(i -> new ItemDto(i.id(), i.servicoId(), i.quantidade(), i.valorUnitario(), i.subtotal()))
                .toList();
    }

    public static OrdemDto ordem(OrdemServicoDocument d) {
        return new OrdemDto(d.id(), d.equipamentoId(), d.tecnicoId(), d.dataAbertura(), d.dataConclusao(),
                d.descricaoProblema(), d.status(), d.valorTotal(),
                d.diagnostico() == null ? null : diagnostico(d.diagnostico()), itens(d));
    }
}
