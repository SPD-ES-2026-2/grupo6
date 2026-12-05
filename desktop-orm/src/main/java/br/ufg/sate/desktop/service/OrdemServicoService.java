package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.dao.DiagnosticoDao;
import br.ufg.sate.desktop.dao.EquipamentoDao;
import br.ufg.sate.desktop.dao.ItemOrdemServicoDao;
import br.ufg.sate.desktop.dao.OrdemServicoDao;
import br.ufg.sate.desktop.dao.ServicoDao;
import br.ufg.sate.desktop.dao.TecnicoDao;
import br.ufg.sate.desktop.model.Diagnostico;
import br.ufg.sate.desktop.model.ItemOrdemServico;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import com.j256.ormlite.support.ConnectionSource;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static br.ufg.sate.desktop.service.ServicoException.Categoria.*;

/** Coordena a abertura, a composição, o orçamento e o ciclo de atendimento. */
public final class OrdemServicoService {
    private static final String ORDEM_AUSENTE = "Ordem de serviço não encontrada.";
    private static final String ITEM_AUSENTE = "Item não encontrado nesta ordem.";

    private final ConnectionSource fonte;
    private final Clock relogio;
    private final OrdemServicoDao ordens;
    private final EquipamentoDao equipamentos;
    private final TecnicoDao tecnicos;
    private final ServicoDao catalogo;
    private final DiagnosticoDao diagnosticos;
    private final ItemOrdemServicoDao itens;

    public OrdemServicoService(ConnectionSource fonte) throws SQLException {
        this(fonte, Clock.systemUTC());
    }

    public OrdemServicoService(ConnectionSource fonte, Clock relogio) throws SQLException {
        this.fonte = fonte;
        this.relogio = Objects.requireNonNull(relogio, "relogio");
        ordens = new OrdemServicoDao(fonte);
        equipamentos = new EquipamentoDao(fonte);
        tecnicos = new TecnicoDao(fonte);
        catalogo = new ServicoDao(fonte);
        diagnosticos = new DiagnosticoDao(fonte);
        itens = new ItemOrdemServicoDao(fonte);
    }

    /** Abre uma ordem sem técnico, com UUID novo. */
    public OrdemServico abrir(UUID equipamentoId, String descricaoProblema) {
        return abrir(UUID.randomUUID(), equipamentoId, descricaoProblema);
    }

    /** Abre e, quando solicitado, atribui o técnico na mesma transação. */
    public OrdemServico abrir(UUID equipamentoId, String descricaoProblema, UUID tecnicoId) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = abrir(equipamentoId, descricaoProblema);
            return tecnicoId == null ? ordem : atribuirTecnico(ordem.getId(), tecnicoId);
        });
    }


    /** Abre uma ordem preservando um UUID previamente atribuído. */
    public OrdemServico abrir(UUID ordemId, UUID equipamentoId, String descricaoProblema) {
        return Operacoes.transacao(fonte, () -> {
            var equipamento = Operacoes.exigir(equipamentos.buscarPorId(equipamentoId), "Equipamento não encontrado.");
            var ordem = new OrdemServico(ordemId, equipamento, relogio.instant(), descricaoProblema);
            ordens.inserir(ordem);
            return exigirCompleta(ordemId);
        });
    }

    public OrdemServico atribuirTecnico(UUID ordemId, UUID tecnicoId) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(ordemId);
            var tecnico = Operacoes.exigir(tecnicos.buscarPorId(tecnicoId), "Técnico não encontrado.");
            ordem.atribuirTecnico(tecnico);
            return atualizarOrdem(ordem);
        });
    }

    public OrdemServico iniciarDiagnostico(UUID ordemId) {
        return alterarOrdem(ordemId, ordem -> ordem.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO));
    }

    public OrdemServico registrarDiagnostico(UUID ordemId, String descricao) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(ordemId);
            exigirFaseDoDiagnostico(ordem);
            if (ordem.getDiagnostico() != null) {
                throw new ServicoException(DUPLICADO, "A ordem já possui diagnóstico.");
            }
            var diagnostico = new Diagnostico(ordem, descricao, relogio.instant());
            ordem.registrarDiagnostico(diagnostico);
            diagnosticos.inserir(diagnostico);
            return exigirCompleta(ordemId);
        });
    }

    /** Ajusta a descrição do diagnóstico preservando sua identidade e sua data. */
    public OrdemServico atualizarDiagnostico(UUID ordemId, String descricao) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(ordemId);
            exigirFaseDoDiagnostico(ordem);
            var atual = Operacoes.exigir(Optional.ofNullable(ordem.getDiagnostico()), "Diagnóstico não encontrado.");
            var atualizado = new Diagnostico(atual.getId(), ordem, descricao, atual.getDataDiagnostico());
            Operacoes.exigirAlteracao(diagnosticos.atualizar(atualizado), "Diagnóstico não encontrado.");
            return exigirCompleta(ordemId);
        });
    }

    /** Adiciona uma ocorrência de serviço com o valor vigente no catálogo. */
    public OrdemServico adicionarServico(UUID ordemId, UUID servicoId, int quantidade) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(ordemId);
            exigirComposicaoEditavel(ordem);
            var servico = Operacoes.exigir(catalogo.buscarPorId(servicoId), "Serviço não encontrado.");
            itens.inserir(new ItemOrdemServico(ordem, servico, quantidade));
            return exigirCompleta(ordemId);
        });
    }

    public OrdemServico atualizarQuantidadeItem(UUID ordemId, UUID itemId, int quantidade) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(ordemId);
            exigirComposicaoEditavel(ordem);
            var item = exigirItem(ordem, itemId);
            var atualizado = new ItemOrdemServico(itemId, ordem, item.getServico(), quantidade, item.getValorUnitario());
            Operacoes.exigirAlteracao(itens.atualizar(atualizado), ITEM_AUSENTE);
            return exigirCompleta(ordemId);
        });
    }

    public OrdemServico removerItem(UUID ordemId, UUID itemId) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(ordemId);
            exigirComposicaoEditavel(ordem);
            var item = exigirItem(ordem, itemId);
            Operacoes.exigirAlteracao(itens.excluir(item.getId()), ITEM_AUSENTE);
            return exigirCompleta(ordemId);
        });
    }

    public List<ItemOrdemServico> consultarItens(UUID ordemId) {
        return Operacoes.exigir(buscarCompleta(ordemId), ORDEM_AUSENTE).getItens();
    }

    public BigDecimal consultarValorTotal(UUID ordemId) {
        return Operacoes.exigir(buscarPorId(ordemId), ORDEM_AUSENTE).getValorTotal();
    }

    /** Apresenta a composição persistida e o total conferido ao carregar a ordem. */
    public OrcamentoApresentado apresentarOrcamento(UUID ordemId) {
        var ordem = alterarOrdem(ordemId, atual -> atual.alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO));
        return OrcamentoApresentado.daOrdem(ordem);
    }

    /** Obtém o orçamento vigente para reapresentação enquanto a ordem aguarda aprovação. */
    public OrcamentoApresentado consultarOrcamento(UUID ordemId) {
        var ordem = Operacoes.exigir(buscarCompleta(ordemId), ORDEM_AUSENTE);
        exigirOrcamentoPendente(ordem);
        return OrcamentoApresentado.daOrdem(ordem);
    }

    /** Autoriza exatamente o orçamento apresentado ao cliente e inicia a manutenção. */
    public OrdemServico aprovarOrcamento(OrcamentoApresentado apresentado) {
        if (apresentado == null) {
            throw new ServicoException(VALIDACAO, "Informe o orçamento apresentado para aprovação.");
        }
        return alterarOrdem(apresentado.ordemId(), ordem -> {
            exigirOrcamentoPendente(ordem);
            if (!apresentado.equals(OrcamentoApresentado.daOrdem(ordem))) {
                throw new ServicoException(REGRA_NEGOCIO, "O orçamento mudou. Apresente a versão atual antes de aprovar.");
            }
            ordem.aprovarOrcamentoEIniciarManutencao();
        });
    }

    private static void exigirOrcamentoPendente(OrdemServico ordem) {
        if (ordem.getStatus() != StatusOrdemServico.AGUARDANDO_APROVACAO) {
            throw new ServicoException(REGRA_NEGOCIO, "A ordem precisa aguardar aprovação do orçamento.");
        }
    }

    public OrdemServico concluirManutencao(UUID ordemId) {
        return alterarOrdem(ordemId, ordem -> ordem.concluir(relogio.instant()));
    }

    public OrdemServico entregarEquipamento(UUID ordemId) {
        return alterarOrdem(ordemId, ordem -> ordem.alterarStatus(StatusOrdemServico.ENTREGUE));
    }

    public OrdemServico cancelarOrdem(UUID ordemId) {
        return alterarOrdem(ordemId, ordem -> ordem.alterarStatus(StatusOrdemServico.CANCELADA));
    }

    /** Retorna uma ordem básica, com referências que podem conter apenas o UUID. */
    public Optional<OrdemServico> buscarPorId(UUID id) {
        return Operacoes.executar(() -> ordens.buscarPorId(id));
    }

    /** Retorna a ordem com diagnóstico, itens, equipamento, cliente, técnico e catálogo. */
    public Optional<OrdemServico> buscarCompleta(UUID id) {
        return Operacoes.executar(() -> ordens.buscarCompleta(id));
    }

    public List<OrdemServico> listar() {
        return Operacoes.executar(ordens::listar);
    }

    public List<OrdemServico> listarPorCliente(UUID clienteId) {
        return Operacoes.executar(() -> ordens.listarPorCliente(clienteId));
    }

    public List<OrdemServico> listarPorEquipamento(UUID equipamentoId) {
        return Operacoes.executar(() -> ordens.listarPorEquipamento(equipamentoId));
    }

    public List<OrdemServico> listarPorTecnico(UUID tecnicoId) {
        return Operacoes.executar(() -> ordens.listarPorTecnico(tecnicoId));
    }

    public List<OrdemServico> listarPorStatus(StatusOrdemServico status) {
        return Operacoes.executar(() -> ordens.listarPorStatus(status));
    }

    public List<OrdemServico> historicoPorEquipamento(UUID equipamentoId) {
        return Operacoes.executar(() -> ordens.historicoPorEquipamento(equipamentoId));
    }

    private OrdemServico alterarOrdem(UUID id, Consumer<OrdemServico> alteracao) {
        return Operacoes.transacao(fonte, () -> {
            var ordem = exigirCompleta(id);
            alteracao.accept(ordem);
            return atualizarOrdem(ordem);
        });
    }

    private OrdemServico atualizarOrdem(OrdemServico ordem) throws SQLException {
        Operacoes.exigirAlteracao(ordens.atualizar(ordem), ORDEM_AUSENTE);
        return exigirCompleta(ordem.getId());
    }

    private OrdemServico exigirCompleta(UUID id) throws SQLException {
        return Operacoes.exigir(ordens.buscarCompleta(id), ORDEM_AUSENTE);
    }

    private static ItemOrdemServico exigirItem(OrdemServico ordem, UUID itemId) {
        if (itemId == null) {
            throw new ServicoException(VALIDACAO, "O identificador do item é obrigatório.");
        }
        return Operacoes.exigir(ordem.getItens().stream().filter(i -> itemId.equals(i.getId())).findFirst(), ITEM_AUSENTE);
    }

    private static void exigirFaseDoDiagnostico(OrdemServico ordem) {
        if (ordem.getStatus() != StatusOrdemServico.EM_DIAGNOSTICO
                && ordem.getStatus() != StatusOrdemServico.AGUARDANDO_APROVACAO) {
            throw new ServicoException(REGRA_NEGOCIO, "O diagnóstico pode ser registrado ou ajustado antes da aprovação, após seu início.");
        }
    }

    private static void exigirComposicaoEditavel(OrdemServico ordem) {
        if (!ordem.getStatus().permiteEditarComposicao()) {
            throw new ServicoException(REGRA_NEGOCIO,
                    "Uma ordem encerrada ou com orçamento aprovado não pode ter seus serviços alterados.");
        }
    }
}
