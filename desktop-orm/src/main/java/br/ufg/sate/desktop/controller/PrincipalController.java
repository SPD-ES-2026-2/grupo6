package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.Navegacao.Tela;
import br.ufg.sate.desktop.app.ServicosDesktop;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;

public final class PrincipalController extends TelaController {
    @FXML private StackPane conteudo;
    @FXML private Label titulo;
    @FXML private ToggleButton dashboard, clientes, equipamentos, tecnicos, catalogo, ordens, historico;
    private Map<Tela, ToggleButton> botoes;
    private Tela ativa;

    public PrincipalController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        botoes = Map.of(Tela.DASHBOARD, dashboard, Tela.CLIENTES, clientes, Tela.EQUIPAMENTOS, equipamentos,
                Tela.TECNICOS, tecnicos, Tela.SERVICOS, catalogo, Tela.ORDENS, ordens, Tela.HISTORICO, historico);
        botoes.forEach((tela, botao) -> botao.setOnAction(evento -> {
            acao(() -> navegacao.mostrar(tela));
            if (ativa != null) {
                botoes.get(ativa).setSelected(true);
            }
        }));
    }

    public void exibir(Tela tela, String tituloTela, Node vista) {
        ativa = tela;
        botoes.get(tela).setSelected(true);
        titulo.setText(tituloTela);
        conteudo.getChildren().setAll(vista);
    }
}
