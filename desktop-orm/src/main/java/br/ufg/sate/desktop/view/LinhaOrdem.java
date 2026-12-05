package br.ufg.sate.desktop.view;

import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.model.Tecnico;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.util.Formatos;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.scene.control.TableView;

/** Projeção das referências básicas de uma listagem, sem auto-refresh do ORM. */
public record LinhaOrdem(OrdemServico ordem, UUID clienteId, String cliente, String equipamento, String tecnico) {
    public static List<LinhaOrdem> carregar(ServicosDesktop servicos, List<OrdemServico> ordens) {
        if (ordens.isEmpty()) {
            return List.of();
        }
        var equipamentos = porId(servicos.equipamentos().listar(), Equipamento::getId);
        var clientes = porId(servicos.clientes().listar(), Cliente::getId);
        var tecnicos = porId(servicos.tecnicos().listar(), Tecnico::getId);
        return ordens.stream().map(ordem -> {
            Equipamento equipamento = equipamentos.get(ordem.getEquipamento().getId());
            UUID clienteId = equipamento == null ? null : equipamento.getCliente().getId();
            Cliente cliente = clientes.get(clienteId);
            Tecnico tecnico = ordem.getTecnico() == null ? null : tecnicos.get(ordem.getTecnico().getId());
            return new LinhaOrdem(ordem, clienteId, cliente == null ? "—" : cliente.getNome(),
                    equipamento == null ? "—" : rotulo(equipamento),
                    tecnico == null ? "—" : tecnico.getNome());
        }).toList();
    }

    public static String rotulo(Equipamento equipamento) {
        return equipamento.getTipo() + " • " + equipamento.getMarca() + " " + equipamento.getModelo()
                + " · " + equipamento.getNumeroSerie();
    }

    public static void configurar(TableView<LinhaOrdem> tabela, boolean completa) {
        Controles.preparar(tabela, "Nenhum atendimento encontrado.");
        Controles.coluna(tabela, "UUID (início)", 103, l -> l.ordem.getId().toString().substring(0, 8));
        if (completa) {
            Controles.coluna(tabela, "Cliente", 120, LinhaOrdem::cliente);
        }
        Controles.coluna(tabela, "Equipamento", 180, LinhaOrdem::equipamento);
        if (completa) {
            Controles.coluna(tabela, "Técnico", 105, LinhaOrdem::tecnico);
        }
        Controles.colunaFormatada(tabela, "Abertura", 127, l -> l.ordem.getDataAbertura(), Formatos::data);
        Controles.status(tabela, l -> l.ordem.getStatus());
        Controles.colunaFormatada(tabela, "Total", 100, l -> l.ordem.getValorTotal(), Formatos::moeda);
    }

    private static <T> Map<UUID, T> porId(List<T> itens, Function<T, UUID> id) {
        return itens.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
