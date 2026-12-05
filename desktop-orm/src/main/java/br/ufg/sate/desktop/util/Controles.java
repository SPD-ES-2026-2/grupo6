package br.ufg.sate.desktop.util;

import br.ufg.sate.desktop.model.StatusOrdemServico;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;

/** Componentes compartilhados de preenchimento de tabelas e seletores. */
public final class Controles {
    private Controles() { }

    public static <T> void preparar(TableView<T> tabela, String vazio) {
        tabela.setPlaceholder(new Label(vazio));
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    public static <T> void coluna(TableView<T> tabela, String titulo, double largura, Function<T, String> texto) {
        var coluna = new TableColumn<T, String>(titulo);
        coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(c -> new ReadOnlyStringWrapper(texto.apply(c.getValue())));
        tabela.getColumns().add(coluna);
    }

    public static <T, V extends Comparable<? super V>> void colunaFormatada(
            TableView<T> tabela, String titulo, double largura, Function<T, V> valor, Function<V, String> formato) {
        var coluna = new TableColumn<T, V>(titulo);
        coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(valor.apply(c.getValue())));
        coluna.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(V item, boolean vazio) {
                super.updateItem(item, vazio);
                setText(vazio ? null : item == null ? "—" : formato.apply(item));
            }
        });
        tabela.getColumns().add(coluna);
    }

    public static <T> void status(TableView<T> tabela, Function<T, StatusOrdemServico> estado) {
        var coluna = new TableColumn<T, StatusOrdemServico>("Status");
        coluna.setPrefWidth(168);
        coluna.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(estado.apply(c.getValue())));
        coluna.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(StatusOrdemServico item, boolean vazio) {
                super.updateItem(item, vazio);
                if (vazio || item == null) {
                    setGraphic(null);
                } else {
                    var etiqueta = new Label();
                    aplicarStatus(etiqueta, item);
                    setGraphic(etiqueta);
                }
            }
        });
        tabela.getColumns().add(coluna);
    }

    public static void aplicarStatus(Label label, StatusOrdemServico estado) {
        label.setText(Formatos.estado(estado));
        label.getStyleClass().setAll("label", "status", "status-" + estado.name().toLowerCase(java.util.Locale.ROOT));
    }

    public static <T> void exibir(ComboBox<T> combo, Function<T, String> texto) {
        combo.setConverter(new StringConverter<>() {
            @Override public String toString(T valor) {
                return valor == null ? "" : texto.apply(valor);
            }
            @Override public T fromString(String entrada) {
                return null; // Seletores não são editáveis.
            }
        });
        combo.setCellFactory(lista -> new ListCell<>() {
            @Override protected void updateItem(T valor, boolean vazio) {
                super.updateItem(valor, vazio);
                setText(vazio || valor == null ? null : texto.apply(valor));
            }
        });
    }

    public static <T> T exigir(T valor, String mensagem) {
        if (valor == null) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor;
    }
}
