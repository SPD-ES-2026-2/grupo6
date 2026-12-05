package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.view.LinhaOrdem;
import java.util.Comparator;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

public final class DashboardController extends TelaController {
    @FXML private Label totalClientes, totalEquipamentos, abertas, diagnostico, aguardando, manutencao, concluidas, entregues;
    @FXML private TableView<LinhaOrdem> recentes;
    @FXML private Button abrirDetalhes;

    public DashboardController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        LinhaOrdem.configurar(recentes, false);
        abrirDetalhes.disableProperty().bind(recentes.getSelectionModel().selectedItemProperty().isNull());
        acao(() -> {
            var ordens = servicos.ordens().listar();
            totalClientes.setText(Integer.toString(servicos.clientes().listar().size()));
            totalEquipamentos.setText(Integer.toString(servicos.equipamentos().listar().size()));
            Map.of(StatusOrdemServico.ABERTA, abertas, StatusOrdemServico.EM_DIAGNOSTICO, diagnostico,
                    StatusOrdemServico.AGUARDANDO_APROVACAO, aguardando, StatusOrdemServico.EM_MANUTENCAO, manutencao,
                    StatusOrdemServico.CONCLUIDA, concluidas, StatusOrdemServico.ENTREGUE, entregues)
                    .forEach((status, label) -> label.setText(Long.toString(
                            ordens.stream().filter(o -> o.getStatus() == status).count())));
            recentes.getItems().setAll(LinhaOrdem.carregar(servicos, ordens.stream()
                    .sorted(Comparator.comparing(OrdemServico::getDataAbertura).reversed()
                            .thenComparing(OrdemServico::getId)).limit(8).toList()));
        });
    }

    @FXML private void detalhes() {
        acao(() -> navegacao.detalhes(Controles.exigir(recentes.getSelectionModel().getSelectedItem(),
                "Selecione um atendimento.").ordem().getId(), Navegacao.Tela.DASHBOARD));
    }
}
