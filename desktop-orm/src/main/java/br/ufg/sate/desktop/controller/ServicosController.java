package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Servico;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.util.Formatos;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

public final class ServicosController extends CadastroController<Servico> {
    @FXML private TextField filtro, nome, valor;
    @FXML private TextArea descricao;

    public ServicosController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        Controles.coluna(tabela, "Nome", 165, Servico::getNome);
        Controles.coluna(tabela, "Descrição", 180, Servico::getDescricao);
        Controles.colunaFormatada(tabela, "Valor-base", 110, Servico::getValorBase, Formatos::moeda);
        preparar("Nenhum registro encontrado.");
    }

    @Override protected List<Servico> consultar() {
        if (filtro.getText().isBlank()) {
            return servicos.catalogo().listar();
        }
        return servicos.catalogo().buscarPorNome(filtro.getText());
    }

    @Override protected void preencher(Servico atual) {
        nome.setText(atual == null ? "" : atual.getNome());
        descricao.setText(atual == null ? "" : atual.getDescricao());
        valor.setText(atual == null ? "" : Formatos.entradaMoeda(atual.getValorBase()));
        nome.setDisable(atual != null);
    }

    @Override protected void gravar(Servico atual) {
        var valorBase = Formatos.lerMoeda(valor.getText());
        if (atual == null) {
            servicos.catalogo().cadastrar(nome.getText(), descricao.getText(), valorBase);
        } else {
            servicos.catalogo().atualizar(atual.getId(), descricao.getText(), valorBase);
        }
    }

    @Override protected void apagar(Servico atual) {
        servicos.catalogo().excluir(atual.getId());
    }
}
