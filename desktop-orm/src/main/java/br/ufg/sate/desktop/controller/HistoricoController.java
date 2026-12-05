package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.util.Formatos;
import br.ufg.sate.desktop.view.LinhaOrdem;
import java.util.stream.Collectors;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;

public final class HistoricoController extends TelaController {
    @FXML private ComboBox<Cliente> cliente;
    @FXML private ComboBox<Equipamento> equipamento;
    @FXML private Button detalhesBotao;
    @FXML private TableView<OrdemServico> tabela;

    public HistoricoController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        Controles.exibir(cliente, c -> c.getNome() + " · " + c.getCpf());
        Controles.exibir(equipamento, LinhaOrdem::rotulo);
        Controles.preparar(tabela, "Selecione um cliente e um equipamento para consultar o histórico.");
        Controles.colunaFormatada(tabela, "Abertura", 129, OrdemServico::getDataAbertura, Formatos::data);
        Controles.colunaFormatada(tabela, "Conclusão", 129, OrdemServico::getDataConclusao, Formatos::data);
        Controles.status(tabela, OrdemServico::getStatus);
        Controles.coluna(tabela, "Diagnóstico", 164, o -> o.getDiagnostico() == null ? "—" : o.getDiagnostico().getDescricao());
        Controles.coluna(tabela, "Serviços e valor histórico", 213, o -> o.getItens().stream()
                .map(i -> i.getServico().getNome() + " × " + i.getQuantidade() + " · " + Formatos.moeda(i.getValorUnitario()))
                .collect(Collectors.joining("; ")));
        Controles.colunaFormatada(tabela, "Total", 95, OrdemServico::getValorTotal, Formatos::moeda);
        detalhesBotao.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty().isNull());
        cliente.valueProperty().addListener((obs, anterior, selecionado) -> acao(() -> {
            equipamento.setValue(null);
            equipamento.getItems().clear();
            tabela.getItems().clear();
            if (selecionado != null) {
                equipamento.getItems().setAll(servicos.equipamentos().listarPorCliente(selecionado.getId()));
            }
        }));
        equipamento.valueProperty().addListener((obs, anterior, selecionado) -> consultar());
        acao(() -> cliente.getItems().setAll(servicos.clientes().listar()));
    }

    @FXML private void consultar() {
        acao(() -> {
            Equipamento selecionado = equipamento.getValue();
            if (selecionado == null) {
                tabela.getItems().clear();
                Controles.preparar(tabela, "Selecione um cliente e um equipamento para consultar o histórico.");
                return;
            }
            Controles.preparar(tabela, "Nenhum atendimento para o equipamento.");
            var consultas = servicos.ordens();
            tabela.getItems().setAll(consultas.historicoPorEquipamento(selecionado.getId()).stream()
                    .flatMap(o -> consultas.buscarCompleta(o.getId()).stream()).toList());
        });
    }

    @FXML private void detalhes() {
        acao(() -> navegacao.detalhes(Controles.exigir(tabela.getSelectionModel().getSelectedItem(),
                "Selecione um atendimento.").getId(), Navegacao.Tela.HISTORICO));
    }
}
