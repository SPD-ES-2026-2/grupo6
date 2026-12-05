package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.util.UUID;
import br.ufg.sate.desktop.persistence.converter.CentavosPersister;
import java.math.BigDecimal;

/** Associação entre ordem e serviço com preço unitário histórico. */
@DatabaseTable(tableName = "item_ordem_servico")
public final class ItemOrdemServico extends Entidade {
    @DatabaseField(columnName = "ordem_servico_id", foreign = true, canBeNull = false)
    private OrdemServico ordemServico;

    @DatabaseField(columnName = "servico_id", foreign = true, canBeNull = false)
    private Servico servico;

    @DatabaseField(canBeNull = false)
    private int quantidade;

    @DatabaseField(columnName = "valor_unitario", canBeNull = false, persisterClass = CentavosPersister.class)
    private BigDecimal valorUnitario;

    ItemOrdemServico() {
        // Usado pelo ORMLite durante a hidratação.
    }

    /** Cria um registro com uma nova identidade global. */
    public ItemOrdemServico(OrdemServico ordemServico, Servico servico, int quantidade, BigDecimal valorUnitario) {
        this(UUID.randomUUID(), ordemServico, servico, quantidade, valorUnitario);
    }

    /** Cria um registro preservando um identificador fornecido pela origem. */
    public ItemOrdemServico(UUID id, OrdemServico ordemServico, Servico servico, int quantidade, BigDecimal valorUnitario) {
        super(id);
        this.ordemServico = referencia(ordemServico, "ordemServico");
        this.servico = referencia(servico, "servico");
        this.quantidade = validarQuantidade(quantidade);
        this.valorUnitario = CentavosPersister.normalizar(valorUnitario);
    }

    /** Retorna ordemServico. */
    public OrdemServico getOrdemServico() {
        return ordemServico;
    }

    /** Retorna servico. */
    public Servico getServico() {
        return servico;
    }

    /** Retorna quantidade. */
    public int getQuantidade() {
        return quantidade;
    }

    /** Retorna valorUnitario. */
    public BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    /** Cria um item copiando o preço atual do catálogo. */
    public ItemOrdemServico(OrdemServico ordemServico, Servico servico, int quantidade) {
        this(ordemServico, servico, quantidade, referencia(servico, "servico").getValorBase());
    }

    /** Calcula o subtotal a partir da quantidade e do preço histórico. */
    public BigDecimal calcularSubtotal() {
        return valorUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    private static int validarQuantidade(int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        return quantidade;
    }
}
