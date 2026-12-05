package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Tecnico;
import br.ufg.sate.desktop.util.Controles;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

public final class TecnicosController extends CadastroController<Tecnico> {
    @FXML private TextField filtro, nome, especialidade, telefone, email;
    @FXML private ComboBox<String> criterio;

    public TecnicosController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        criterio.getItems().setAll("Nome", "Especialidade");
        criterio.getSelectionModel().selectFirst();
        Controles.coluna(tabela, "Nome", 145, Tecnico::getNome);
        Controles.coluna(tabela, "Especialidade", 128, Tecnico::getEspecialidade);
        Controles.coluna(tabela, "Telefone", 98, Tecnico::getTelefone);
        Controles.coluna(tabela, "E-mail", 158, Tecnico::getEmail);
        preparar("Nenhum registro encontrado.");
    }

    @Override protected List<Tecnico> consultar() {
        if (filtro.getText().isBlank()) {
            return servicos.tecnicos().listar();
        }
        var consulta = servicos.tecnicos();
        return "Especialidade".equals(criterio.getValue())
                ? consulta.buscarPorEspecialidade(filtro.getText()) : consulta.buscarPorNome(filtro.getText());
    }

    @Override protected void preencher(Tecnico atual) {
        nome.setText(atual == null ? "" : atual.getNome());
        especialidade.setText(atual == null ? "" : atual.getEspecialidade());
        telefone.setText(atual == null ? "" : atual.getTelefone());
        email.setText(atual == null ? "" : atual.getEmail());
    }

    @Override protected void gravar(Tecnico atual) {
        if (atual == null) {
            servicos.tecnicos().cadastrar(nome.getText(), especialidade.getText(), telefone.getText(), email.getText());
        } else {
            servicos.tecnicos().atualizar(atual.getId(), nome.getText(), especialidade.getText(), telefone.getText(), email.getText());
        }
    }

    @Override protected void apagar(Tecnico atual) {
        servicos.tecnicos().excluir(atual.getId());
    }
}
