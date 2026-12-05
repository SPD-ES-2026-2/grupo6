package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import java.util.UUID;

/** Identidade compartilhada pelas entidades persistentes do desktop. */
abstract class Entidade {
    @DatabaseField(id = true, canBeNull = false, dataType = DataType.UUID)
    private UUID id;

    Entidade() {
        // O identificador será preenchido pelo ORMLite.
    }

    Entidade(UUID id) {
        this.id = obrigatorio(id, "id");
    }

    /** Retorna o identificador global da entidade. */
    public final UUID getId() {
        return id;
    }

    static <T> T obrigatorio(T valor, String campo) {
        if (valor == null) {
            throw new IllegalArgumentException(campo + " é obrigatório.");
        }
        return valor;
    }

    static String textoObrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório.");
        }
        return valor.strip();
    }

    static <T extends Entidade> T referencia(T entidade, String campo) {
        obrigatorio(entidade, campo);
        obrigatorio(entidade.getId(), campo + ".id");
        return entidade;
    }

    @Override
    public final boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        return id != null && outro != null && getClass() == outro.getClass()
                && id.equals(((Entidade) outro).id);
    }

    @Override
    public final int hashCode() {
        return 31 * getClass().hashCode() + (id == null ? 0 : id.hashCode());
    }

    @Override
    public final String toString() {
        return getClass().getSimpleName() + "[id=" + id + "]";
    }
}
