package br.ufg.sate.desktop.app;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TitledPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;

/** Verificação gráfica optativa. Exige uma sessão gráfica e um banco que ainda não exista. */
public final class VerificacaoGrafica {
    private static final String CLIENTE = "Cliente Demonstração";
    private static final String DIAGNOSTICO = "Conector desgastado e acúmulo de resíduos.";
    private final Path capturas;
    private Stage janela;
    private Scene cena;
    private SateApplication aplicacao;

    private VerificacaoGrafica(Path capturas) {
        this.capturas = capturas;
    }

    public static void main(String[] argumentos) throws Exception {
        if (argumentos.length != 2) {
            throw new IllegalArgumentException("Informe o caminho de um novo SQLite temporário e a pasta das capturas.");
        }
        Path arquivo = Path.of(argumentos[0]);
        if (Files.exists(arquivo)) {
            throw new IllegalArgumentException("O banco para verificação gráfica precisa ser novo.");
        }
        Path capturas = Path.of(argumentos[1]);
        Files.createDirectories(capturas);
        var resultado = new CompletableFuture<Void>();
        Platform.startup(() -> Platform.runLater(() -> {
            try {
                Platform.setImplicitExit(false);
                new VerificacaoGrafica(capturas).executar(arquivo);
                resultado.complete(null);
            } catch (Throwable falha) {
                resultado.completeExceptionally(falha);
            } finally {
                Platform.exit();
            }
        }));
        resultado.get(100, TimeUnit.SECONDS);
    }

    private void executar(Path arquivo) throws Exception {
        try {
            abrir(arquivo);
            exigir("0".equals(ler("totalClientes")), "Painel deveria começar zerado.");
            menu("clientes");
            fluxoDialogo("Dados inválidos", () -> botao("Salvar"));
            texto("nome", CLIENTE);
            texto("cpf", "00123456789");
            texto("telefone", "0000-0000");
            texto("email", "cliente@example.test");
            botao("Salvar");
            exigir(tabela("tabela").getItems().size() == 1, "Cadastro não apareceu na tabela.");
            capturar("02-clientes");

            menu("equipamentos");
            texto("tipo", "Notebook");
            texto("marca", "Marca Exemplo");
            texto("modelo", "Modelo A");
            texto("serie", "DEMO-001");
            escolher("proprietario", 0);
            botao("Salvar");
            exigir(tabela("tabela").getItems().size() == 1, "Equipamento não cadastrado.");
            capturar("03-equipamentos");

            menu("tecnicos");
            texto("nome", "Técnico Demonstração");
            texto("especialidade", "Eletrônica");
            texto("telefone", "0000-0001");
            texto("email", "tecnico@example.test");
            botao("Salvar");
            exigir(tabela("tabela").getItems().size() == 1, "Técnico não cadastrado.");
            capturar("04-tecnicos");

            menu("catalogo");
            cadastrarServico("Reparo", "Troca de conector", "80,00");
            cadastrarServico("Limpeza", "Limpeza interna", "10,50");
            exigir(tabela("tabela").getItems().size() == 2, "Catálogo deveria ter dois serviços.");
            capturar("05-servicos");

            menu("ordens");
            ((TitledPane) campo("formulario")).setExpanded(true);
            layout();
            escolher("clienteNovo", 0);
            exigir(combo("equipamentoNovo").getItems().size() == 1, "Equipamento do cliente não disponível.");
            escolher("equipamentoNovo", 0);
            texto("problema", "O equipamento aquece e perde a conexão.");
            botao("Abrir ordem");
            exigir(tabela("tabela").getItems().size() == 1, "A lista deveria ter uma ordem aberta.");
            capturar("06-ordens");
            botao("Abrir detalhes");
            exigir("Aberta".equals(ler("status")), "Estado inicial incorreto.");
            String uuid = ler("identificador");
            escolher("tecnicoNovo", 0);
            botao("Atribuir técnico");
            exigir("Técnico Demonstração".equals(ler("tecnico")), "Técnico não persistido.");
            capturar("07-detalhes-ordem");

            botao("Iniciar diagnóstico");
            aba("Diagnóstico");
            texto("descricaoDiagnostico", DIAGNOSTICO);
            botao("Registrar diagnóstico");
            exigir(ler("dataDiagnostico").startsWith("Registrado em"), "Data do diagnóstico ausente.");
            capturar("08-diagnostico");

            aba("Serviços");
            var lista = combo("catalogo");
            for (int i = 0; i < lista.getItems().size(); i++) {
                escolher("catalogo", i);
                var servico = (br.ufg.sate.desktop.model.Servico) lista.getValue();
                texto("quantidade", "Limpeza".equals(servico.getNome()) ? "2" : "1");
                botao("Incluir serviço");
            }
            exigir("R$ 101,00".equals(ler("total")), "Total dos dois serviços incorreto.");
            botao("Apresentar orçamento");
            exigir("Aguardando aprovação".equals(ler("status")), "Apresentação não avançou o estado.");
            exigir("R$ 101,00".equals(ler("totalOrcamento")), "Total apresentado incorreto.");
            exigir(tabela("tabelaOrcamento").getItems().size() == 2, "Composição exibida incompleta.");
            capturar("09-orcamento");
            aba("Serviços");
            tabela("tabelaItens").getSelectionModel().selectFirst();
            String anterior = ((TextInputControl) campo("quantidade")).getText();
            texto("quantidade", "9");
            botao("Atualizar quantidade");
            aba("Orçamento");
            exigir(campo("aprovar").isDisabled() && ler("situacaoOrcamento").contains("mudou"),
                    "A alteração não invalidou o orçamento exibido.");
            aba("Serviços");
            tabela("tabelaItens").getSelectionModel().selectFirst();
            texto("quantidade", anterior);
            botao("Atualizar quantidade");
            aba("Orçamento");
            botao("Visualizar orçamento vigente");

            fluxoDialogo("Aprovar orçamento", () -> botao("Registrar aprovação"));
            exigir("Em manutenção".equals(ler("status")), "A aprovação não iniciou a manutenção.");
            exigir(!campo("editorItens").isVisible(), "Os itens ficaram editáveis após aprovação.");
            botao("Concluir manutenção");
            botao("Registrar entrega");
            exigir("Entregue".equals(ler("status")), "O atendimento não terminou em Entregue.");

            menu("historico");
            escolher("cliente", 0);
            escolher("equipamento", 0);
            exigir(tabela("tabela").getItems().size() == 1, "Histórico não recuperou o atendimento.");
            capturar("10-historico");
            tabela("tabela").getSelectionModel().selectFirst();
            botao("Abrir detalhes");
            exigir(uuid.equals(ler("identificador")), "O histórico mudou o UUID.");
            exigir(!campo("acoesFluxo").isVisible(), "O histórico mostrou ações de alteração.");
        } finally {
            fechar();
        }

        try {
            abrir(arquivo);
            exigir("1".equals(ler("entregues")), "O painel reaberto não recuperou a ordem entregue.");
            capturar("01-dashboard");
            menu("historico");
            escolher("cliente", 0);
            escolher("equipamento", 0);
            tabela("tabela").getSelectionModel().selectFirst();
            botao("Abrir detalhes");
            exigir("Entregue".equals(ler("status")), "Estado final não persistiu.");
            exigir("R$ 101,00".equals(ler("total")), "Total não persistiu.");
            exigir(!"—".equals(ler("conclusao")), "Data de conclusão não persistiu.");
            aba("Diagnóstico");
            exigir(DIAGNOSTICO.equals(((TextInputControl) campo("descricaoDiagnostico")).getText()),
                    "Descrição do diagnóstico não persistiu.");
        } finally {
            fechar();
        }
        System.out.println("VERIFICACAO GRAFICA OK: formularios, alerta, atendimento, orcamento, historico e reabertura.");
    }

    private void abrir(Path arquivo) throws Exception {
        janela = new Stage();
        aplicacao = new SateApplication();
        aplicacao.abrirJanela(janela, arquivo);
        janela.setTitle("SATE — Verificação gráfica");
        cena = janela.getScene();
        layout();
    }

    private void fechar() throws Exception {
        janela.close();
        aplicacao.stop();
    }


    private void cadastrarServico(String nome, String descricao, String valor) {
        texto("nome", nome);
        texto("descricao", descricao);
        texto("valor", valor);
        botao("Salvar");
    }

    private void menu(String id) {
        ((ButtonBase) cena.lookup("#" + id)).fire();
        layout();
    }

    private void botao(String texto) {
        layout();
        var botao = cena.getRoot().lookupAll(".button").stream()
                .filter(n -> n instanceof Button b && texto.equals(b.getText()) && b.isVisible())
                .map(Button.class::cast).findFirst().orElseThrow(() -> new AssertionError("Botão indisponível: " + texto));
        exigir(!botao.isDisabled(), "Botão desabilitado: " + texto);
        botao.fire();
        layout();
    }

    private void fluxoDialogo(String titulo, Runnable abrir) {
        var verificado = new boolean[1];
        Platform.runLater(() -> {
            for (var janela : Window.getWindows().stream().toList()) {
                if (janela.isShowing() && janela.getScene() != null && janela.getScene().getRoot() instanceof DialogPane painel) {
                    verificado[0] = titulo.equals(painel.getHeaderText());
                    var escolha = painel.getButtonTypes().stream()
                            .filter(b -> b.getButtonData().isDefaultButton()).findFirst().orElse(painel.getButtonTypes().getFirst());
                    ((Button) painel.lookupButton(escolha)).fire();
                    return;
                }
            }
        });
        abrir.run();
        exigir(verificado[0], "Diálogo esperado não apareceu: " + titulo);
    }

    private void aba(String texto) {
        var abas = (TabPane) campo("abas");
        abas.getSelectionModel().select(abas.getTabs().stream().filter(t -> texto.equals(t.getText())).findFirst().orElseThrow());
        layout();
    }

    private void texto(String id, String texto) {
        ((TextInputControl) campo(id)).setText(texto);
    }

    private void escolher(String id, int indice) {
        var combo = combo(id);
        exigir(combo.getItems().size() > indice, "Seletor sem opção: " + id);
        combo.getSelectionModel().select(indice);
        layout();
    }

    private ComboBox<?> combo(String id) {
        return (ComboBox<?>) campo(id);
    }

    private TableView<?> tabela(String id) {
        return (TableView<?>) campo(id);
    }

    private String ler(String id) {
        return ((Label) campo(id)).getText();
    }

    private Node campo(String id) {
        Node node = cena.lookup("#conteudo").lookup("#" + id);
        exigir(node != null, "Controle ausente: " + id);
        return node;
    }

    private void layout() {
        cena.getRoot().applyCss();
        cena.getRoot().layout();
    }

    private void capturar(String nome) throws Exception {
        layout();
        var imagem = cena.snapshot(null);
        int largura = (int) imagem.getWidth();
        int altura = (int) imagem.getHeight();
        var png = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        int[] pixels = new int[largura * altura];
        imagem.getPixelReader().getPixels(0, 0, largura, altura,
                javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, largura);
        png.setRGB(0, 0, largura, altura, pixels, 0, largura);
        ImageIO.write(png, "png", capturas.resolve(nome + ".png").toFile());
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }
}
