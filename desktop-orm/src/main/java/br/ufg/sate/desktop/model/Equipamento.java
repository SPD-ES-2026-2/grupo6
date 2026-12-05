package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.util.UUID;

/** Equipamento vinculado a exatamente um cliente. */
@DatabaseTable(tableName = "equipamento")
public final class Equipamento extends Entidade {
    @DatabaseField(canBeNull = false)
    private String tipo;

    @DatabaseField(canBeNull = false)
    private String marca;

    @DatabaseField(canBeNull = false)
    private String modelo;

    @DatabaseField(columnName = "numero_serie", canBeNull = false)
    private String numeroSerie;

    @DatabaseField(columnName = "cliente_id", foreign = true, canBeNull = false)
    private Cliente cliente;

    Equipamento() {
        // Usado pelo ORMLite durante a hidratação.
    }

    /** Cria um registro com uma nova identidade global. */
    public Equipamento(String tipo, String marca, String modelo, String numeroSerie, Cliente cliente) {
        this(UUID.randomUUID(), tipo, marca, modelo, numeroSerie, cliente);
    }

    /** Cria um registro preservando um identificador fornecido pela origem. */
    public Equipamento(UUID id, String tipo, String marca, String modelo, String numeroSerie, Cliente cliente) {
        super(id);
        this.tipo = textoObrigatorio(tipo, "tipo");
        this.marca = textoObrigatorio(marca, "marca");
        this.modelo = textoObrigatorio(modelo, "modelo");
        this.numeroSerie = textoObrigatorio(numeroSerie, "numeroSerie");
        this.cliente = referencia(cliente, "cliente");
    }

    /** Retorna tipo. */
    public String getTipo() {
        return tipo;
    }

    /** Retorna marca. */
    public String getMarca() {
        return marca;
    }

    /** Retorna modelo. */
    public String getModelo() {
        return modelo;
    }

    /** Retorna numeroSerie. */
    public String getNumeroSerie() {
        return numeroSerie;
    }

    /** Retorna cliente. */
    public Cliente getCliente() {
        return cliente;
    }
}
