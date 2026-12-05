package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.util.Mensagens;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

abstract class CadastroController<T> extends TelaController {
    @FXML protected TableView<T> tabela;
    @FXML private Button excluirBotao;
    @FXML private Label mensagem, tituloFormulario;

    CadastroController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    protected void preparar(String vazio) {
        Controles.preparar(tabela, vazio);
        excluirBotao.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty().isNull());
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antigo, atual) -> {
            if (atual == null) {
                limpar();
            } else {
                preencher(atual);
                tituloFormulario.setText("Editar cadastro");
            }
        });
        acao(this::recarregar);
    }

    @FXML protected void pesquisar() { acao(this::recarregar); }

    @FXML protected void novo() {
        limpar();
        mensagem.setText("");
    }

    @FXML protected void salvar() {
        acao(() -> {
            T selecionado = tabela.getSelectionModel().getSelectedItem();
            gravar(selecionado);
            recarregar();
            limpar();
            mensagem.setText(selecionado == null ? "Cadastro realizado." : "Cadastro atualizado.");
        });
    }

    @FXML protected void excluir() {
        acao(() -> {
            T selecionado = Controles.exigir(tabela.getSelectionModel().getSelectedItem(), "Selecione um cadastro.");
            if (Mensagens.confirmar(navegacao.janela(), "Excluir cadastro", "Deseja excluir o registro selecionado?")) {
                apagar(selecionado);
                recarregar();
                limpar();
                mensagem.setText("Cadastro excluído.");
            }
        });
    }

    private void limpar() {
        tabela.getSelectionModel().clearSelection();
        preencher(null);
        tituloFormulario.setText("Novo cadastro");
    }

    private void recarregar() {
        tabela.getItems().setAll(consultar());
    }

    protected abstract List<T> consultar();
    protected abstract void preencher(T atual);
    protected abstract void gravar(T atual);
    protected abstract void apagar(T atual);
}
