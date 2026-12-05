package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.model.Tecnico;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.util.Formatos;
import br.ufg.sate.desktop.view.LinhaOrdem;
import java.util.Comparator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;

public final class OrdensController extends TelaController {
    @FXML private TableView<LinhaOrdem> tabela;
    @FXML private ComboBox<Cliente> clienteFiltro, clienteNovo;
    @FXML private ComboBox<Equipamento> equipamentoFiltro, equipamentoNovo;
    @FXML private ComboBox<Tecnico> tecnicoFiltro, tecnicoNovo;
    @FXML private ComboBox<StatusOrdemServico> statusFiltro;
    @FXML private TextArea problema;
    @FXML private Label mensagem;
    @FXML private Button detalhesBotao;
    @FXML private TitledPane formulario;

    public OrdensController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        LinhaOrdem.configurar(tabela, true);
        detalhesBotao.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty().isNull());
        Controles.exibir(clienteFiltro, c -> c.getNome() + " · " + c.getCpf());
        Controles.exibir(clienteNovo, c -> c.getNome() + " · " + c.getCpf());
        Controles.exibir(equipamentoFiltro, LinhaOrdem::rotulo);
        Controles.exibir(equipamentoNovo, LinhaOrdem::rotulo);
        Controles.exibir(tecnicoFiltro, t -> t.getNome() + " · " + t.getEspecialidade());
        Controles.exibir(tecnicoNovo, t -> t.getNome() + " · " + t.getEspecialidade());
        Controles.exibir(statusFiltro, Formatos::estado);
        statusFiltro.getItems().setAll(StatusOrdemServico.values());
        clienteNovo.valueProperty().addListener((obs, anterior, cliente) -> acao(() -> {
            equipamentoNovo.setValue(null);
            equipamentoNovo.getItems().clear();
            if (cliente != null) {
                equipamentoNovo.getItems().setAll(servicos.equipamentos().listarPorCliente(cliente.getId()));
            }
        }));
        acao(() -> {
            var clientes = servicos.clientes().listar();
            clienteFiltro.getItems().setAll(clientes);
            clienteNovo.getItems().setAll(clientes);
            equipamentoFiltro.getItems().setAll(servicos.equipamentos().listar());
            var tecnicos = servicos.tecnicos().listar();
            tecnicoFiltro.getItems().setAll(tecnicos);
            tecnicoNovo.getItems().setAll(tecnicos);
            recarregar();
        });
    }

    @FXML private void filtrar() { acao(this::recarregar); }

    @FXML private void limpar() {
        limparFiltros();
        filtrar();
    }

    @FXML private void abrirOrdem() {
        acao(() -> {
            var equipamento = Controles.exigir(equipamentoNovo.getValue(), "Selecione o equipamento.");
            var tecnico = tecnicoNovo.getValue();
            var ordem = servicos.ordens().abrir(equipamento.getId(), problema.getText(),
                    tecnico == null ? null : tecnico.getId());
            formulario.setExpanded(false);
            clienteNovo.setValue(null);
            tecnicoNovo.setValue(null);
            problema.clear();
            limparFiltros();
            recarregar();
            tabela.getItems().stream().filter(l -> l.ordem().getId().equals(ordem.getId()))
                    .findFirst().ifPresent(tabela.getSelectionModel()::select);
            mensagem.setText("Ordem aberta com sucesso.");
        });
    }

    @FXML private void detalhes() {
        acao(() -> navegacao.detalhes(Controles.exigir(tabela.getSelectionModel().getSelectedItem(),
                "Selecione uma ordem.").ordem().getId(), Navegacao.Tela.ORDENS));
    }

    private void limparFiltros() {
        clienteFiltro.setValue(null);
        equipamentoFiltro.setValue(null);
        tecnicoFiltro.setValue(null);
        statusFiltro.setValue(null);
    }

    private void recarregar() {
        var consulta = servicos.ordens();
        Cliente cliente = clienteFiltro.getValue();
        Equipamento equipamento = equipamentoFiltro.getValue();
        Tecnico tecnico = tecnicoFiltro.getValue();
        StatusOrdemServico estado = statusFiltro.getValue();
        var ordens = equipamento != null ? consulta.listarPorEquipamento(equipamento.getId())
                : cliente != null ? consulta.listarPorCliente(cliente.getId())
                : tecnico != null ? consulta.listarPorTecnico(tecnico.getId())
                : estado != null ? consulta.listarPorStatus(estado) : consulta.listar();
        tabela.getItems().setAll(LinhaOrdem.carregar(servicos, ordens).stream()
                .filter(l -> cliente == null || cliente.getId().equals(l.clienteId()))
                .filter(l -> tecnico == null || tecnico.equals(l.ordem().getTecnico()))
                .filter(l -> estado == null || estado == l.ordem().getStatus())
                .sorted(Comparator.comparing((LinhaOrdem l) -> l.ordem().getDataAbertura()).reversed()
                        .thenComparing(l -> l.ordem().getId())).toList());
    }
}
