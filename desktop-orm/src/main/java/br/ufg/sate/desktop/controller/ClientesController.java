package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.util.Controles;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

public final class ClientesController extends CadastroController<Cliente> {
    @FXML private TextField filtro, nome, cpf, telefone, email;
    @FXML private ComboBox<String> criterio;

    public ClientesController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        criterio.getItems().setAll("Nome", "CPF");
        criterio.getSelectionModel().selectFirst();
        Controles.coluna(tabela, "Nome", 160, Cliente::getNome);
        Controles.coluna(tabela, "CPF", 105, Cliente::getCpf);
        Controles.coluna(tabela, "Telefone", 98, Cliente::getTelefone);
        Controles.coluna(tabela, "E-mail", 165, Cliente::getEmail);
        preparar("Nenhum registro encontrado.");
    }

    @Override protected List<Cliente> consultar() {
        if (filtro.getText().isBlank()) {
            return servicos.clientes().listar();
        }
        var consulta = servicos.clientes();
        return switch (criterio.getValue()) {
            case "CPF" -> consulta.buscarPorCpf(filtro.getText()).stream().toList();
            default -> consulta.buscarPorNome(filtro.getText());
        };
    }

    @Override protected void preencher(Cliente atual) {
        nome.setText(atual == null ? "" : atual.getNome());
        cpf.setText(atual == null ? "" : atual.getCpf());
        telefone.setText(atual == null ? "" : atual.getTelefone());
        email.setText(atual == null ? "" : atual.getEmail());
    }

    @Override protected void gravar(Cliente atual) {
        if (atual == null) {
            servicos.clientes().cadastrar(nome.getText(), cpf.getText(), telefone.getText(), email.getText());
        } else {
            servicos.clientes().atualizar(atual.getId(), nome.getText(), cpf.getText(), telefone.getText(), email.getText());
        }
    }

    @Override protected void apagar(Cliente atual) {
        servicos.clientes().excluir(atual.getId());
    }
}
