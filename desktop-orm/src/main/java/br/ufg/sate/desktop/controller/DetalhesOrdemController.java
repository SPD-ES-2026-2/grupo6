package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.model.ItemOrdemServico;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.model.Servico;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.model.Tecnico;
import br.ufg.sate.desktop.service.OrcamentoApresentado;
import br.ufg.sate.desktop.util.AcoesOrdem;
import br.ufg.sate.desktop.util.Controles;
import br.ufg.sate.desktop.util.Formatos;
import br.ufg.sate.desktop.util.Mensagens;
import br.ufg.sate.desktop.view.LinhaOrdem;
import java.math.BigDecimal;
import java.util.UUID;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;

public final class DetalhesOrdemController extends TelaController {
    @FXML private Label identificador, resumoEquipamento, status, total, cliente, tecnico, abertura, conclusao, problema;
    @FXML private Label dataDiagnostico, situacaoOrcamento, totalOrcamento, diagnosticoOrcamento, mensagem;
    @FXML private TextArea descricaoDiagnostico;
    @FXML private TextField quantidade;
    @FXML private ComboBox<Servico> catalogo;
    @FXML private ComboBox<Tecnico> tecnicoNovo;
    @FXML private TableView<ItemOrdemServico> tabelaItens;
    @FXML private TableView<OrcamentoApresentado.ItemResumo> tabelaOrcamento;
    @FXML private Button atribuir, iniciar, salvarDiagnostico, incluir, atualizarQuantidade, remover;
    @FXML private Button apresentar, visualizar, aprovar, concluir, entregar, cancelar;
    @FXML private FlowPane editorItens, editorTecnico, acoesFluxo;
    @FXML private TabPane abas;
    @FXML private Tab abaOrcamento;
    private UUID id;
    private Navegacao.Tela origem;
    private OrdemServico ordem;
    private OrcamentoApresentado apresentado;
    private boolean reapresentar;

    public DetalhesOrdemController(ServicosDesktop servicos, Navegacao navegacao) {
        super(servicos, navegacao);
    }

    @FXML private void initialize() {
        Controles.exibir(catalogo, s -> s.getNome() + " · " + Formatos.moeda(s.getValorBase()));
        Controles.exibir(tecnicoNovo, t -> t.getNome() + " · " + t.getEspecialidade());
        Controles.preparar(tabelaItens, "Nenhum serviço associado.");
        Controles.coluna(tabelaItens, "Serviço", 210, i -> i.getServico().getNome());
        Controles.colunaFormatada(tabelaItens, "Quantidade", 96, ItemOrdemServico::getQuantidade, Object::toString);
        Controles.colunaFormatada(tabelaItens, "Valor unitário histórico", 160, ItemOrdemServico::getValorUnitario, Formatos::moeda);
        Controles.colunaFormatada(tabelaItens, "Subtotal", 115, ItemOrdemServico::calcularSubtotal, Formatos::moeda);
        tabelaItens.getSelectionModel().selectedItemProperty().addListener((obs, anterior, item) -> {
            if (item != null) {
                quantidade.setText(Integer.toString(item.getQuantidade()));
            }
            if (ordem != null) {
                atualizarAcoes();
            }
        });

        Controles.preparar(tabelaOrcamento, "Nenhum serviço no orçamento.");
        Controles.coluna(tabelaOrcamento, "Serviço", 210, OrcamentoApresentado.ItemResumo::nomeServico);
        Controles.colunaFormatada(tabelaOrcamento, "Quantidade", 96, OrcamentoApresentado.ItemResumo::quantidade, Object::toString);
        Controles.colunaFormatada(tabelaOrcamento, "Valor unitário", 145, OrcamentoApresentado.ItemResumo::valorUnitario, Formatos::moeda);
        Controles.colunaFormatada(tabelaOrcamento, "Subtotal", 115,
                i -> i.valorUnitario().multiply(BigDecimal.valueOf(i.quantidade())), Formatos::moeda);
    }

    public void abrir(UUID id, Navegacao.Tela origem) {
        this.id = id;
        this.origem = origem;
        if (!somenteConsulta()) {
            catalogo.getItems().setAll(servicos.catalogo().listar());
            tecnicoNovo.getItems().setAll(servicos.tecnicos().listar());
        }
        atualizar();
    }

    private void atualizar() {
        ordem = servicos.ordens().buscarCompleta(id)
                .orElseThrow(() -> new IllegalArgumentException("Ordem de serviço não encontrada."));
        identificador.setText(id.toString());
        resumoEquipamento.setText(LinhaOrdem.rotulo(ordem.getEquipamento()));
        Controles.aplicarStatus(status, ordem.getStatus());
        total.setText(Formatos.moeda(ordem.getValorTotal()));
        cliente.setText(ordem.getEquipamento().getCliente().getNome());
        tecnico.setText(ordem.getTecnico() == null ? "Sem técnico atribuído" : ordem.getTecnico().getNome());
        tecnicoNovo.setValue(ordem.getTecnico());
        abertura.setText(Formatos.data(ordem.getDataAbertura()));
        conclusao.setText(Formatos.data(ordem.getDataConclusao()));
        problema.setText(ordem.getDescricaoProblema());
        var diagnostico = ordem.getDiagnostico();
        descricaoDiagnostico.setText(diagnostico == null ? "" : diagnostico.getDescricao());
        dataDiagnostico.setText(diagnostico == null ? "Sem diagnóstico registrado."
                : "Registrado em " + Formatos.data(diagnostico.getDataDiagnostico()));
        salvarDiagnostico.setText(diagnostico == null ? "Registrar diagnóstico" : "Atualizar diagnóstico");
        tabelaItens.getItems().setAll(ordem.getItens());
        atualizarOrcamento();
        atualizarAcoes();
    }

    private void atualizarOrcamento() {
        boolean pendente = ordem.getStatus() == StatusOrdemServico.AGUARDANDO_APROVACAO;
        if (!pendente || somenteConsulta()) {
            apresentado = null;
            tabelaOrcamento.getItems().setAll(ordem.getItens().stream()
                    .map(i -> new OrcamentoApresentado.ItemResumo(i.getId(), i.getServico().getId(),
                            i.getServico().getNome(), i.getQuantidade(), i.getValorUnitario())).toList());
            diagnosticoOrcamento.setText(ordem.getDiagnostico() == null ? "Sem diagnóstico registrado."
                    : ordem.getDiagnostico().getDescricao());
            totalOrcamento.setText(Formatos.moeda(ordem.getValorTotal()));
            situacaoOrcamento.setText("Composição registrada no atendimento.");
        } else if (apresentado == null) {
            tabelaOrcamento.getItems().clear();
            diagnosticoOrcamento.setText("");
            totalOrcamento.setText("—");
            situacaoOrcamento.setText(reapresentar
                    ? "O orçamento mudou. Exiba e apresente a versão atual antes de aprovar."
                    : "Visualize o orçamento vigente antes de registrar a aprovação.");
        } else {
            tabelaOrcamento.getItems().setAll(apresentado.itens());
            diagnosticoOrcamento.setText(apresentado.diagnostico() == null ? "Sem diagnóstico registrado."
                    : apresentado.diagnostico().descricao());
            totalOrcamento.setText(Formatos.moeda(apresentado.valorTotal()));
            situacaoOrcamento.setText("Orçamento apresentado · confirme a autorização do cliente para aprovar.");
        }
    }

    private void atualizarAcoes() {
        AcoesOrdem acoes = AcoesOrdem.de(ordem.getStatus());
        boolean leitura = somenteConsulta();
        boolean itemSelecionado = tabelaItens.getSelectionModel().getSelectedItem() != null;
        mostrar(editorTecnico, !leitura && acoes.atribuir());
        atribuir.setDisable(leitura || !acoes.atribuir());
        mostrar(acoesFluxo, !leitura && (acoes.iniciar() || acoes.apresentar()
                || acoes.concluir() || acoes.entregar() || acoes.cancelar()));
        mostrar(iniciar, !leitura && acoes.iniciar());
        mostrar(apresentar, !leitura && acoes.apresentar());
        mostrar(concluir, !leitura && acoes.concluir());
        mostrar(entregar, !leitura && acoes.entregar());
        mostrar(cancelar, !leitura && acoes.cancelar());
        mostrar(salvarDiagnostico, !leitura && acoes.diagnostico());
        descricaoDiagnostico.setEditable(!leitura && acoes.diagnostico());
        mostrar(editorItens, !leitura && acoes.editarItens());
        incluir.setDisable(leitura || !acoes.editarItens());
        atualizarQuantidade.setDisable(leitura || !acoes.editarItens() || !itemSelecionado);
        remover.setDisable(leitura || !acoes.editarItens() || !itemSelecionado);
        mostrar(visualizar, !leitura && acoes.aprovar());
        mostrar(aprovar, !leitura && acoes.aprovar());
        aprovar.setDisable(leitura || !acoes.aprovar() || apresentado == null);
    }

    private static void mostrar(javafx.scene.Node controle, boolean visivel) {
        controle.setManaged(visivel);
        controle.setVisible(visivel);
    }

    private boolean somenteConsulta() {
        return origem == Navegacao.Tela.HISTORICO;
    }

    @FXML private void voltar() {
        acao(() -> navegacao.mostrar(origem));
    }

    @FXML private void atribuir() {
        mudar(() -> servicos.ordens().atribuirTecnico(id,
                Controles.exigir(tecnicoNovo.getValue(), "Selecione um técnico.").getId()), "Técnico atribuído.");
    }

    @FXML private void iniciar() {
        mudar(() -> servicos.ordens().iniciarDiagnostico(id), "Diagnóstico iniciado.");
    }

    @FXML private void salvarDiagnostico() {
        alterarComposicao(() -> {
            if (ordem.getDiagnostico() == null) {
                servicos.ordens().registrarDiagnostico(id, descricaoDiagnostico.getText());
            } else {
                servicos.ordens().atualizarDiagnostico(id, descricaoDiagnostico.getText());
            }
        }, "Diagnóstico salvo.");
    }

    @FXML private void incluir() {
        alterarComposicao(() -> servicos.ordens().adicionarServico(id,
                Controles.exigir(catalogo.getValue(), "Selecione um serviço.").getId(), quantidadeInformada()), "Serviço incluído.");
    }

    @FXML private void atualizarQuantidade() {
        alterarComposicao(() -> servicos.ordens().atualizarQuantidadeItem(id,
                itemSelecionado().getId(), quantidadeInformada()), "Quantidade atualizada.");
    }

    @FXML private void remover() {
        acao(() -> {
            var item = itemSelecionado();
            if (Mensagens.confirmar(navegacao.janela(), "Remover serviço", "Remover o item selecionado desta ordem?")) {
                alterarComposicao(() -> servicos.ordens().removerItem(id, item.getId()), "Serviço removido.");
            }
        });
    }

    @FXML private void apresentar() {
        mudar(() -> {
            apresentado = servicos.ordens().apresentarOrcamento(id);
            reapresentar = false;
            abas.getSelectionModel().select(abaOrcamento);
        }, "Orçamento apresentado.");
    }

    @FXML private void visualizar() {
        mudar(() -> {
            apresentado = servicos.ordens().consultarOrcamento(id);
            reapresentar = false;
        }, "Orçamento vigente exibido.");
    }

    @FXML private void aprovar() {
        acao(() -> {
            OrcamentoApresentado exibido = Controles.exigir(apresentado, "Visualize o orçamento antes de aprovar.");
            if (Mensagens.confirmar(navegacao.janela(), "Aprovar orçamento",
                    "O cliente autorizou o orçamento exibido de " + Formatos.moeda(exibido.valorTotal())
                            + "? A aprovação inicia a manutenção e bloqueia a composição.")) {
                // Mantém o objeto exibido; uma mudança concorrente é rejeitada pelo serviço.
                try {
                    servicos.ordens().aprovarOrcamento(exibido);
                } catch (br.ufg.sate.desktop.service.ServicoException falha) {
                    apresentado = null;
                    reapresentar = true;
                    try {
                        atualizar();
                    } catch (RuntimeException recarga) {
                        falha.addSuppressed(recarga);
                        atualizarOrcamento();
                        atualizarAcoes();
                    }
                    throw falha;
                }
                apresentado = null;
                atualizar();
                mensagem.setText("Orçamento aprovado. Manutenção iniciada.");
            }
        });
    }

    @FXML private void concluir() {
        mudar(() -> servicos.ordens().concluirManutencao(id), "Manutenção concluída.");
    }

    @FXML private void entregar() {
        mudar(() -> servicos.ordens().entregarEquipamento(id), "Entrega registrada.");
    }

    @FXML private void cancelar() {
        if (Mensagens.confirmar(navegacao.janela(), "Cancelar ordem",
                "Deseja cancelar a ordem? O atendimento permanecerá no histórico.")) {
            mudar(() -> servicos.ordens().cancelarOrdem(id), "Ordem cancelada.");
        }
    }

    private void alterarComposicao(Evento evento, String texto) {
        mudar(() -> {
            evento.executar();
            if (apresentado != null) {
                apresentado = null;
                reapresentar = true;
            }
        }, texto);
    }

    private void mudar(Evento evento, String texto) {
        acao(() -> {
            evento.executar();
            atualizar();
            mensagem.setText(texto);
        });
    }

    private ItemOrdemServico itemSelecionado() {
        return Controles.exigir(tabelaItens.getSelectionModel().getSelectedItem(), "Selecione um item.");
    }

    private int quantidadeInformada() {
        try {
            return Integer.parseInt(quantidade.getText().strip());
        } catch (NumberFormatException falha) {
            throw new IllegalArgumentException("Informe a quantidade como um número inteiro.", falha);
        }
    }
}
