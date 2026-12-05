package br.ufg.sate.desktop.model;

import br.ufg.sate.desktop.persistence.converter.CentavosPersister;
import br.ufg.sate.desktop.persistence.converter.InstantMillisPersister;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Ordem de serviço com transições explícitas e valores derivados dos itens. */
@DatabaseTable(tableName = "ordem_servico")
public final class OrdemServico extends Entidade {
    @DatabaseField(columnName = "equipamento_id", foreign = true, canBeNull = false)
    private Equipamento equipamento;

    @DatabaseField(columnName = "tecnico_id", foreign = true)
    private Tecnico tecnico;

    @DatabaseField(columnName = "data_abertura", canBeNull = false, persisterClass = InstantMillisPersister.class)
    private Instant dataAbertura;

    @DatabaseField(columnName = "data_conclusao", persisterClass = InstantMillisPersister.class)
    private Instant dataConclusao;

    @DatabaseField(columnName = "descricao_problema", canBeNull = false)
    private String descricaoProblema;

    @DatabaseField(canBeNull = false, dataType = DataType.ENUM_STRING)
    private StatusOrdemServico status;

    @DatabaseField(columnName = "valor_total", canBeNull = false, persisterClass = CentavosPersister.class)
    private BigDecimal valorTotal;

    // A composição é carregada explicitamente para evitar consultas implícitas.
    private List<ItemOrdemServico> itens;
    private Diagnostico diagnostico;

    OrdemServico() {
        // O ORMLite hidrata apenas os campos persistentes.
    }

    /** Abre uma ordem com novo UUID. */
    public OrdemServico(Equipamento equipamento, Instant dataAbertura, String descricaoProblema) {
        this(UUID.randomUUID(), equipamento, dataAbertura, descricaoProblema);
    }

    /** Abre uma ordem que conserva o UUID fornecido pela origem. */
    public OrdemServico(UUID id, Equipamento equipamento, Instant dataAbertura, String descricaoProblema) {
        super(id);
        this.equipamento = referencia(equipamento, "equipamento");
        this.dataAbertura = InstantMillisPersister.normalizar(obrigatorio(dataAbertura, "dataAbertura"));
        this.descricaoProblema = textoObrigatorio(descricaoProblema, "descricaoProblema");
        status = StatusOrdemServico.ABERTA;
        valorTotal = BigDecimal.valueOf(0, 2);
        itens = new ArrayList<>();
    }

    /** Retorna o equipamento associado. */
    public Equipamento getEquipamento() {
        return equipamento;
    }

    /** Retorna o técnico atribuído, quando houver. */
    public Tecnico getTecnico() {
        return tecnico;
    }

    /** Retorna o instante de abertura. */
    public Instant getDataAbertura() {
        return dataAbertura;
    }

    /** Retorna o instante de conclusão, quando houver. */
    public Instant getDataConclusao() {
        return dataConclusao;
    }

    /** Retorna a descrição inicial do problema. */
    public String getDescricaoProblema() {
        return descricaoProblema;
    }

    /** Retorna o estado atual do atendimento. */
    public StatusOrdemServico getStatus() {
        return status;
    }

    /** Retorna o total calculado ou recuperado da persistência. */
    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    /** Atribui um técnico identificado à ordem em andamento. */
    public void atribuirTecnico(Tecnico tecnico) {
        exigirOrdemEditavel();
        this.tecnico = referencia(tecnico, "tecnico");
    }

    /**
     * Completa a hidratação de uma ordem lida pelo ORM.
     * A camada de persistência deve fornecer todos os itens e o diagnóstico, quando houver.
     */
    public void carregarComposicao(Collection<ItemOrdemServico> itensPersistidos, Diagnostico diagnosticoPersistido) {
        if (itens != null) {
            throw new IllegalStateException("A composição da ordem já está carregada.");
        }
        List<ItemOrdemServico> carregados = new ArrayList<>(obrigatorio(itensPersistidos, "itens"));
        Set<UUID> ids = new HashSet<>();
        for (ItemOrdemServico item : carregados) {
            validarVinculo(referencia(item, "item").getOrdemServico());
            if (!ids.add(item.getId())) {
                throw new IllegalArgumentException("A composição contém um item repetido.");
            }
        }
        if (diagnosticoPersistido != null) {
            validarVinculo(referencia(diagnosticoPersistido, "diagnostico").getOrdemServico());
        }
        if (somarItens(carregados).compareTo(valorTotal) != 0) {
            throw new IllegalArgumentException("A soma dos itens não corresponde ao total persistido.");
        }
        itens = carregados;
        diagnostico = diagnosticoPersistido;
    }

    /** Retorna uma cópia imutável dos itens da ordem. */
    public List<ItemOrdemServico> getItens() {
        exigirComposicaoCarregada();
        return List.copyOf(itens);
    }

    /** Retorna o diagnóstico, quando houver. */
    public Diagnostico getDiagnostico() {
        exigirComposicaoCarregada();
        return diagnostico;
    }

    /** Associa um item da própria ordem e atualiza o total sem arredondar. */
    public void adicionarItem(ItemOrdemServico item) {
        exigirComposicaoEditavel();
        exigirComposicaoCarregada();
        validarVinculo(referencia(item, "item").getOrdemServico());
        if (itens.contains(item)) {
            throw new IllegalArgumentException("O item já está associado à ordem.");
        }
        BigDecimal novoTotal = CentavosPersister.normalizar(valorTotal.add(item.calcularSubtotal()));
        itens.add(item);
        valorTotal = novoTotal;
    }

    /** Soma os subtotais de todos os itens da ordem carregada. */
    public BigDecimal calcularValorTotal() {
        exigirComposicaoCarregada();
        return somarItens(itens);
    }

    /** Registra o único diagnóstico permitido para esta ordem. */
    public void registrarDiagnostico(Diagnostico diagnostico) {
        exigirComposicaoEditavel();
        exigirComposicaoCarregada();
        if (this.diagnostico != null) {
            throw new IllegalStateException("A ordem já possui diagnóstico.");
        }
        validarVinculo(referencia(diagnostico, "diagnostico").getOrdemServico());
        this.diagnostico = diagnostico;
    }

    /** Executa transições que dispensam dados adicionais de aprovação ou conclusão. */
    public void alterarStatus(StatusOrdemServico destino) {
        obrigatorio(destino, "status");
        if (destino == StatusOrdemServico.EM_MANUTENCAO || destino == StatusOrdemServico.CONCLUIDA) {
            throw new IllegalStateException("Use a operação de aprovação ou conclusão da ordem.");
        }
        exigirTransicao(destino);
        status = destino;
    }

    /** Autoriza a manutenção como parte da operação de aprovação do orçamento. */
    public void aprovarOrcamentoEIniciarManutencao() {
        exigirTransicao(StatusOrdemServico.EM_MANUTENCAO);
        status = StatusOrdemServico.EM_MANUTENCAO;
    }

    /** Conclui a manutenção registrando um instante igual ou posterior à abertura. */
    public void concluir(Instant conclusao) {
        exigirTransicao(StatusOrdemServico.CONCLUIDA);
        Instant data = InstantMillisPersister.normalizar(obrigatorio(conclusao, "dataConclusao"));
        if (data.isBefore(dataAbertura)) {
            throw new IllegalArgumentException("A conclusão deve ser igual ou posterior à abertura.");
        }
        dataConclusao = data;
        status = StatusOrdemServico.CONCLUIDA;
    }

    private void exigirTransicao(StatusOrdemServico destino) {
        if (!status.permite(destino)) {
            throw new IllegalStateException("Transição inválida de " + status + " para " + destino + ".");
        }
    }

    private void exigirOrdemEditavel() {
        if (status.terminal()) {
            throw new IllegalStateException("A ordem entregue ou cancelada está encerrada.");
        }
    }

    private void exigirComposicaoEditavel() {
        if (!status.permiteEditarComposicao()) {
            throw new IllegalStateException("A composição está bloqueada após a aprovação ou o encerramento.");
        }
    }

    private void exigirComposicaoCarregada() {
        if (itens == null) {
            throw new IllegalStateException("Carregue a composição da ordem antes de acessá-la.");
        }
    }

    private void validarVinculo(OrdemServico ordem) {
        if (!equals(ordem)) {
            throw new IllegalArgumentException("A associação pertence a outra ordem.");
        }
    }

    private static BigDecimal somarItens(Collection<ItemOrdemServico> itens) {
        BigDecimal soma = BigDecimal.valueOf(0, 2);
        for (ItemOrdemServico item : itens) {
            soma = soma.add(item.calcularSubtotal());
        }
        return CentavosPersister.normalizar(soma);
    }
}
