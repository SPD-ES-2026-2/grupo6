package br.ufg.sate.desktop.app;

import br.ufg.sate.desktop.controller.DetalhesOrdemController;
import br.ufg.sate.desktop.controller.PrincipalController;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Objects;
import java.util.UUID;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Window;

/** Carrega telas FXML na mesma janela e injeta o contexto Desktop. */
public final class Navegacao {
    public enum Tela {
        DASHBOARD("dashboard", "Visão geral"),
        CLIENTES("clientes", "Clientes"),
        EQUIPAMENTOS("equipamentos", "Equipamentos"),
        TECNICOS("tecnicos", "Técnicos"),
        SERVICOS("servicos", "Serviços"),
        ORDENS("ordens-servico", "Ordens de serviço"),
        HISTORICO("historico", "Histórico de manutenção");

        private final String recurso;
        private final String titulo;

        Tela(String recurso, String titulo) {
            this.recurso = recurso;
            this.titulo = titulo;
        }
    }

    private final ServicosDesktop servicos;
    private final Window janela;
    private PrincipalController principal;

    public Navegacao(ServicosDesktop servicos, Window janela) {
        this.servicos = servicos;
        this.janela = janela;
    }

    Parent carregarPrincipal() throws IOException {
        var loader = loader("main");
        Parent raiz = loader.load();
        principal = loader.getController();
        mostrar(Tela.DASHBOARD);
        return raiz;
    }

    public Window janela() {
        return janela;
    }

    public void mostrar(Tela tela) throws IOException {
        principal.exibir(tela, tela.titulo, loader(tela.recurso).load());
    }

    public void detalhes(UUID ordem, Tela origem) throws IOException {
        var loader = loader("detalhes-ordem-servico");
        Parent vista = loader.load();
        DetalhesOrdemController controller = loader.getController();
        controller.abrir(ordem, origem);
        principal.exibir(origem, "Detalhes da ordem", vista);
    }

    private FXMLLoader loader(String recurso) {
        var url = Objects.requireNonNull(getClass().getResource("/fxml/" + recurso + ".fxml"), recurso);
        var loader = new FXMLLoader(url);
        loader.setControllerFactory(tipo -> {
            try {
                return tipo.getConstructor(ServicosDesktop.class, Navegacao.class).newInstance(servicos, this);
            } catch (InvocationTargetException e) {
                throw new IllegalStateException("Não foi possível construir o controller.", e.getCause());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Controller FXML incompatível.", e);
            }
        });
        return loader;
    }
}
