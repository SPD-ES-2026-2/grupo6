package br.ufg.sate.desktop.util;

import br.ufg.sate.desktop.service.ServicoException;
import java.lang.System.Logger.Level;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Mensagens públicas e confirmação de operações explícitas. */
public final class Mensagens {
    private static final System.Logger LOG = System.getLogger(Mensagens.class.getName());

    private Mensagens() { }

    public static boolean confirmar(Window janela, String titulo, String texto) {
        var cancelar = new ButtonType("Voltar", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        var aceitar = new ButtonType("Confirmar", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        Alert alerta = alerta(janela, Alert.AlertType.CONFIRMATION, titulo, texto);
        alerta.getButtonTypes().setAll(cancelar, aceitar);
        return alerta.showAndWait().orElse(cancelar) == aceitar;
    }

    public static void erro(Window janela, Exception falha) {
        if (falha instanceof ServicoException servico) {
            var tipo = servico.getCategoria() == ServicoException.Categoria.PERSISTENCIA
                    ? Alert.AlertType.ERROR : Alert.AlertType.WARNING;
            String titulo = switch (servico.getCategoria()) {
                case VALIDACAO -> "Dados inválidos";
                case NAO_ENCONTRADO -> "Registro não encontrado";
                case DUPLICADO -> "Registro duplicado";
                case REGRA_NEGOCIO -> "Operação não permitida";
                case PERSISTENCIA -> "Falha de persistência";
            };
            if (servico.getCause() != null) {
                LOG.log(Level.WARNING, "Falha tratada ({0}): {1}", titulo, servico.getCause().getClass().getSimpleName());
            }
            alerta(janela, tipo, titulo, servico.getMessage()).showAndWait();
        } else if (falha instanceof IllegalArgumentException validacao) {
            alerta(janela, Alert.AlertType.WARNING, "Confira os dados", validacao.getMessage()).showAndWait();
        } else {
            LOG.log(Level.ERROR, "Falha na interface: {0}", falha.getClass().getName());
            alerta(janela, Alert.AlertType.ERROR, "Falha na operação",
                    "Não foi possível concluir a operação. Tente novamente.").showAndWait();
        }
    }

    private static Alert alerta(Window janela, Alert.AlertType tipo, String titulo, String texto) {
        var alerta = new Alert(tipo);
        if (janela != null && janela.isShowing()) {
            alerta.initOwner(janela);
            alerta.getDialogPane().getStylesheets().add(Mensagens.class.getResource("/css/sate.css").toExternalForm());
        }
        alerta.setTitle("SATE");
        alerta.setHeaderText(titulo);
        alerta.setContentText(texto);
        return alerta;
    }
}
