package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.util.UUID;
import br.ufg.sate.desktop.persistence.converter.InstantMillisPersister;
import java.time.Instant;

/** Diagnóstico que pertence a uma única ordem de serviço. */
@DatabaseTable(tableName = "diagnostico")
public final class Diagnostico extends Entidade {
    @DatabaseField(columnName = "ordem_servico_id", foreign = true, canBeNull = false, unique = true)
    private OrdemServico ordemServico;

    @DatabaseField(canBeNull = false)
    private String descricao;

    @DatabaseField(columnName = "data_diagnostico", canBeNull = false, persisterClass = InstantMillisPersister.class)
    private Instant dataDiagnostico;

    Diagnostico() {
        // Usado pelo ORMLite durante a hidratação.
    }

    /** Cria um registro com uma nova identidade global. */
    public Diagnostico(OrdemServico ordemServico, String descricao, Instant dataDiagnostico) {
        this(UUID.randomUUID(), ordemServico, descricao, dataDiagnostico);
    }

    /** Cria um registro preservando um identificador fornecido pela origem. */
    public Diagnostico(UUID id, OrdemServico ordemServico, String descricao, Instant dataDiagnostico) {
        super(id);
        this.ordemServico = referencia(ordemServico, "ordemServico");
        this.descricao = textoObrigatorio(descricao, "descricao");
        this.dataDiagnostico = InstantMillisPersister.normalizar(obrigatorio(dataDiagnostico, "dataDiagnostico"));
    }

    /** Retorna ordemServico. */
    public OrdemServico getOrdemServico() {
        return ordemServico;
    }

    /** Retorna descricao. */
    public String getDescricao() {
        return descricao;
    }

    /** Retorna dataDiagnostico. */
    public Instant getDataDiagnostico() {
        return dataDiagnostico;
    }
}
