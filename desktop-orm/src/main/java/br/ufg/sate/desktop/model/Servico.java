package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.util.UUID;
import br.ufg.sate.desktop.persistence.converter.CentavosPersister;
import java.math.BigDecimal;

/** Serviço de catálogo e seu preço vigente. */
@DatabaseTable(tableName = "servico")
public final class Servico extends Entidade {
    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false)
    private String descricao;

    @DatabaseField(columnName = "valor_base", canBeNull = false, persisterClass = CentavosPersister.class)
    private BigDecimal valorBase;

    Servico() {
        // Usado pelo ORMLite durante a hidratação.
    }

    /** Cria um registro com uma nova identidade global. */
    public Servico(String nome, String descricao, BigDecimal valorBase) {
        this(UUID.randomUUID(), nome, descricao, valorBase);
    }

    /** Cria um registro preservando um identificador fornecido pela origem. */
    public Servico(UUID id, String nome, String descricao, BigDecimal valorBase) {
        super(id);
        this.nome = textoObrigatorio(nome, "nome");
        this.descricao = textoObrigatorio(descricao, "descricao");
        this.valorBase = CentavosPersister.normalizar(valorBase);
    }

    /** Retorna nome. */
    public String getNome() {
        return nome;
    }

    /** Retorna descricao. */
    public String getDescricao() {
        return descricao;
    }

    /** Retorna valorBase. */
    public BigDecimal getValorBase() {
        return valorBase;
    }

    /** Atualiza o preço vigente; itens existentes preservam o preço contratado. */
    public void atualizarValorBase(BigDecimal valorBase) {
        this.valorBase = CentavosPersister.normalizar(valorBase);
    }
}
