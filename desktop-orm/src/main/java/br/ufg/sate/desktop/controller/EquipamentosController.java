package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.model.Cliente;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import br.ufg.sate.desktop.util.Controles;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

public final class EquipamentosController extends CadastroController<Equipamento> {
    @FXML private TextField filtro, tipo, marca, modelo, serie;
    @FXML private ComboBox<Cliente> proprietario, clienteFiltro;
    private final Map<UUID, String> nomes = new HashMap<>();

    public EquipamentosController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        Controles.exibir(proprietario, c -> c.getNome() + " · " + c.getCpf());
        Controles.exibir(clienteFiltro, c -> c.getNome() + " · " + c.getCpf());
        Controles.coluna(tabela, "Tipo", 96, Equipamento::getTipo);
        Controles.coluna(tabela, "Marca", 90, Equipamento::getMarca);
        Controles.coluna(tabela, "Modelo", 105, Equipamento::getModelo);
        Controles.coluna(tabela, "Série", 95, Equipamento::getNumeroSerie);
        Controles.coluna(tabela, "Cliente", 127, e -> nomes.getOrDefault(e.getCliente().getId(), "—"));
        preparar("Nenhum registro encontrado.");
    }

    @Override protected List<Equipamento> consultar() {
        var clientes = servicos.clientes().listar();
        nomes.clear();
        clientes.forEach(c -> nomes.put(c.getId(), c.getNome()));
        Cliente selecionado = clienteFiltro.getValue();
        clienteFiltro.getItems().setAll(clientes);
        clienteFiltro.setValue(selecionado == null ? null : clientes.stream().filter(selecionado::equals).findFirst().orElse(null));
        proprietario.getItems().setAll(clientes);
        var consulta = servicos.equipamentos();
        var encontrados = filtro.getText().isBlank()
                ? (selecionado == null ? consulta.listar() : consulta.listarPorCliente(selecionado.getId()))
                : consulta.buscarPorNumeroSerie(filtro.getText());
        return selecionado == null ? encontrados
                : encontrados.stream().filter(e -> selecionado.equals(e.getCliente())).toList();
    }

    @FXML private void limparFiltros() {
        clienteFiltro.setValue(null);
        filtro.clear();
        pesquisar();
    }

    @Override protected void preencher(Equipamento atual) {
        tipo.setText(atual == null ? "" : atual.getTipo());
        marca.setText(atual == null ? "" : atual.getMarca());
        modelo.setText(atual == null ? "" : atual.getModelo());
        serie.setText(atual == null ? "" : atual.getNumeroSerie());
        proprietario.setValue(atual == null ? null : proprietario.getItems().stream()
                .filter(atual.getCliente()::equals).findFirst().orElse(null));
    }

    @Override protected void gravar(Equipamento atual) {
        Cliente cliente = Controles.exigir(proprietario.getValue(), "Selecione o cliente proprietário.");
        if (atual == null) {
            servicos.equipamentos().cadastrar(cliente.getId(), tipo.getText(), marca.getText(), modelo.getText(), serie.getText());
        } else {
            servicos.equipamentos().atualizar(atual.getId(), cliente.getId(), tipo.getText(), marca.getText(), modelo.getText(), serie.getText());
        }
    }

    @Override protected void apagar(Equipamento atual) {
        servicos.equipamentos().excluir(atual.getId());
    }
}
