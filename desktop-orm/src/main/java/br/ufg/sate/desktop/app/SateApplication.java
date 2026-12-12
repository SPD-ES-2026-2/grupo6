package br.ufg.sate.desktop.app;

import br.ufg.sate.desktop.persistence.DatabaseManager;
import br.ufg.sate.desktop.util.Mensagens;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Ponto de composição e ciclo de vida da aplicação Desktop. */
public final class SateApplication extends Application {
    private DatabaseManager banco;
    private br.ufg.sate.integrador.AdaptadorRedis integracao;

    @Override
    public void start(Stage janela) {
        try {
            String caminho = getParameters().getNamed().get("banco");
            abrirJanela(janela, caminho == null ? null : Path.of(caminho));
        } catch (Exception falha) {
            Mensagens.erro(janela, falha);
            Platform.exit();
        }
    }

    void abrirJanela(Stage janela, Path caminho) throws SQLException, IOException {
        com.j256.ormlite.logger.Logger.setGlobalLogLevel(com.j256.ormlite.logger.Level.WARNING);
        banco = caminho == null ? new DatabaseManager() : new DatabaseManager(caminho);
        String uriRedis = System.getenv("SATE_REDIS_URI");
        if (uriRedis != null && !uriRedis.isBlank()) {
            integracao = banco.integrarClientes(uriRedis, System.getenv().getOrDefault("SATE_REDIS_PREFIX", "sate"));
        }
        var navegacao = new Navegacao(ServicosDesktop.criar(banco.connectionSource()), janela);
        var cena = new Scene(navegacao.carregarPrincipal(), 1220, 790);
        cena.getStylesheets().add(getClass().getResource("/css/sate.css").toExternalForm());
        janela.setTitle("SATE — Sistema de Assistência Técnica de Equipamentos");
        janela.setMinWidth(1024);
        janela.setMinHeight(700);
        janela.setScene(cena);
        janela.show();
    }

    @Override
    public void stop() throws SQLException {
        if (integracao != null) {
            integracao.close();
        }
        if (banco != null) {
            banco.close();
            banco = null;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
