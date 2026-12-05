package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.dao.DiagnosticoDao;
import br.ufg.sate.desktop.dao.ItemOrdemServicoDao;
import br.ufg.sate.desktop.model.Diagnostico;
import br.ufg.sate.desktop.model.ItemOrdemServico;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.persistence.DatabaseManager;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static br.ufg.sate.desktop.service.ServicoException.Categoria.*;
import static org.junit.jupiter.api.Assertions.*;

class AtendimentoServiceTest {
    private static final Instant INSTANTE = Instant.parse("2026-05-10T15:30:45.123Z");
    private static final Clock RELOGIO = Clock.fixed(INSTANTE, ZoneOffset.UTC);

    @TempDir Path pasta;
    private Path arquivo;
    private DatabaseManager banco;
    private ClienteService clientes;
    private EquipamentoService equipamentos;
    private TecnicoService tecnicos;
    private ServicoService catalogo;
    private OrdemServicoService ordens;

    @BeforeEach
    void abrirBanco() throws SQLException {
        arquivo = pasta.resolve("atendimento.db");
        conectar();
    }

    private void conectar() throws SQLException {
        banco = new DatabaseManager(arquivo);
        var fonte = banco.connectionSource();
        clientes = new ClienteService(fonte);
        equipamentos = new EquipamentoService(fonte);
        tecnicos = new TecnicoService(fonte);
        catalogo = new ServicoService(fonte);
        ordens = new OrdemServicoService(fonte, RELOGIO);
    }

    @AfterEach
    void fecharBanco() throws SQLException {
        if (banco != null) {
            banco.close();
        }
    }

    @Test
    void entregaAtendimentoCompletoELeHistoricoDepoisDeReabrirBanco() throws SQLException {
        var cliente = clientes.cadastrar("Cliente Exemplo", "001.234.567-89", "001", "cliente@example.test");
        var equipamento = equipamentos.cadastrar(cliente.getId(), "Notebook", "Exemplo", "A", "001");
        var tecnico = tecnicos.cadastrar("Técnico Exemplo", "Placas", "002", "tecnico@example.test");
        var reparo = catalogo.cadastrar("Reparo", "Reparo de placa", new BigDecimal("80.00"));
        var limpeza = catalogo.cadastrar("Limpeza", "Limpeza interna", new BigDecimal("10.50"));

        UUID ordemId = UUID.randomUUID();
        var aberta = ordens.abrir(ordemId, equipamento.getId(), "Aquecimento");
        assertEquals(ordemId, aberta.getId());
        assertEquals(INSTANTE, aberta.getDataAbertura());
        assertNull(aberta.getTecnico());
        assertEquals(new BigDecimal("0.00"), aberta.getValorTotal());
        ordens.atribuirTecnico(ordemId, tecnico.getId());
        ordens.iniciarDiagnostico(ordemId);
        ordens.registrarDiagnostico(ordemId, "Resíduos e falha em componente");
        var comReparo = ordens.adicionarServico(ordemId, reparo.getId(), 1);
        assertEquals(new BigDecimal("80.00"), comReparo.getValorTotal());
        var comDoisItens = ordens.adicionarServico(ordemId, limpeza.getId(), 2);
        assertEquals(new BigDecimal("101.00"), comDoisItens.getValorTotal());
        catalogo.atualizar(reparo.getId(), "Descrição atualizada", new BigDecimal("90.00"));
        assertEquals(new BigDecimal("101.00"), ordens.consultarValorTotal(ordemId));
        var apresentado = ordens.apresentarOrcamento(ordemId);
        assertEquals(new BigDecimal("101.00"), apresentado.valorTotal());
        assertEquals(StatusOrdemServico.AGUARDANDO_APROVACAO, ordens.buscarPorId(ordemId).orElseThrow().getStatus());
        assertEquals(StatusOrdemServico.EM_MANUTENCAO, ordens.aprovarOrcamento(apresentado).getStatus());
        rejeitar(REGRA_NEGOCIO, () -> ordens.adicionarServico(ordemId, limpeza.getId(), 1));
        ordens.concluirManutencao(ordemId);
        assertEquals(StatusOrdemServico.ENTREGUE, ordens.entregarEquipamento(ordemId).getStatus());

        fecharBanco();
        conectar();
        var completa = ordens.buscarCompleta(ordemId).orElseThrow();
        assertEquals(StatusOrdemServico.ENTREGUE, completa.getStatus());
        assertEquals(INSTANTE, completa.getDataConclusao());
        assertEquals(equipamento.getId(), completa.getEquipamento().getId());
        assertEquals(cliente.getId(), completa.getEquipamento().getCliente().getId());
        assertEquals(tecnico.getId(), completa.getTecnico().getId());
        assertEquals("Resíduos e falha em componente", completa.getDiagnostico().getDescricao());
        assertEquals(INSTANTE, completa.getDiagnostico().getDataDiagnostico());
        assertEquals(ordemId, completa.getDiagnostico().getOrdemServico().getId());
        assertEquals(2, completa.getItens().size());
        var historico = completa.getItens().stream().filter(x -> x.getServico().equals(reparo)).findFirst().orElseThrow();
        assertEquals(new BigDecimal("80.00"), historico.getValorUnitario());
        assertEquals(new BigDecimal("101.00"), completa.getValorTotal());
        assertEquals(completa, ordens.historicoPorEquipamento(equipamento.getId()).getFirst());
        assertEquals(completa, ordens.listarPorCliente(cliente.getId()).getFirst());
        assertEquals(completa, ordens.listarPorTecnico(tecnico.getId()).getFirst());
        assertEquals(completa, ordens.listarPorStatus(StatusOrdemServico.ENTREGUE).getFirst());
        assertEquals(completa, ordens.listarPorEquipamento(equipamento.getId()).getFirst());
        assertEquals(completa, ordens.listar().getFirst());
        assertThrows(IllegalStateException.class, () -> ordens.buscarPorId(ordemId).orElseThrow().getItens());
        rejeitar(REGRA_NEGOCIO, () -> ordens.removerItem(ordemId, historico.getId()));
    }

    @Test
    void protegeCadastrosReferenciadosEAtribuicaoHistoricaDeCliente() {
        var cliente = clientes.cadastrar("Cliente", "00123456789", "01", "cliente@example.test");
        var outro = clientes.cadastrar("Outro", "00223456789", "02", "outro@example.test");
        var equipamento = equipamentos.cadastrar(cliente.getId(), "Notebook", "Marca", "A", "001");
        equipamentos.cadastrar(cliente.getId(), "Notebook", "Marca", "B", "001");
        assertEquals(2, equipamentos.listarPorCliente(cliente.getId()).size());
        assertEquals(2, equipamentos.buscarPorNumeroSerie("001").size());
        rejeitar(NAO_ENCONTRADO, () -> equipamentos.cadastrar(UUID.randomUUID(), "Tipo", "Marca", "Modelo", "002"));
        equipamentos.atualizar(equipamento.getId(), outro.getId(), "Notebook", "Marca", "A1", "001");
        var ordem = ordens.abrir(equipamento.getId(), "Problema");
        rejeitar(REGRA_NEGOCIO, () -> equipamentos.atualizar(equipamento.getId(), cliente.getId(), "Notebook", "Marca", "A2", "001"));
        assertEquals(outro.getId(), ordens.buscarCompleta(ordem.getId()).orElseThrow().getEquipamento().getCliente().getId());

        var tecnico = tecnicos.cadastrar("Técnico", "Placas", "03", "t@example.test");
        ordens.atribuirTecnico(ordem.getId(), tecnico.getId());
        var servico = catalogo.cadastrar("Limpeza", "Descrição", BigDecimal.ONE);
        ordens.adicionarServico(ordem.getId(), servico.getId(), 1);
        rejeitar(REGRA_NEGOCIO, () -> clientes.excluir(outro.getId()));
        rejeitar(REGRA_NEGOCIO, () -> equipamentos.excluir(equipamento.getId()));
        rejeitar(REGRA_NEGOCIO, () -> tecnicos.excluir(tecnico.getId()));
        rejeitar(REGRA_NEGOCIO, () -> catalogo.excluir(servico.getId()));
    }

    @Test
    void atualizaCadastrosPreservandoUuidETraduzErros() {
        var cliente = clientes.cadastrar("Cliente", "00123456789", "01", "cliente@example.test");
        assertEquals(cliente, clientes.buscarPorCpf("001.234.567-89").orElseThrow());
        rejeitar(DUPLICADO, () -> clientes.cadastrar("Outro", "001.234.567-89", "02", "outro@example.test"));
        assertTrue(clientes.buscarPorId(UUID.randomUUID()).isEmpty());
        clientes.atualizar(cliente.getId(), "Cliente Atualizado", "001.234.567-89", "003", cliente.getEmail());
        assertEquals(cliente.getId(), clientes.buscarPorNome("Cliente Atualizado").getFirst().getId());
        assertEquals(1, clientes.listar().size());

        var tecnico = tecnicos.cadastrar("Técnico", "Placas", "01", "t@example.test");
        tecnicos.atualizar(tecnico.getId(), "Técnico", "Suporte", "02", tecnico.getEmail());
        assertEquals(tecnico, tecnicos.buscarPorNome("Técnico").getFirst());
        assertEquals(tecnico, tecnicos.buscarPorEspecialidade("Suporte").getFirst());
        assertTrue(tecnicos.buscarPorId(UUID.randomUUID()).isEmpty());
        assertEquals(1, tecnicos.listar().size());

        rejeitar(VALIDACAO, () -> catalogo.cadastrar("Serviço", "Descrição", new BigDecimal("-1.00")));
        rejeitar(VALIDACAO, () -> catalogo.cadastrar("Serviço", "Descrição", new BigDecimal("0.001")));
        var servico = catalogo.cadastrar("Serviço", "Descrição", BigDecimal.ONE);
        assertEquals(servico, catalogo.buscarPorNome("Serviço").getFirst());
        assertEquals(servico, catalogo.buscarPorId(servico.getId()).orElseThrow());
        assertEquals(1, catalogo.listar().size());
        catalogo.excluir(servico.getId());
        tecnicos.excluir(tecnico.getId());
        clientes.excluir(cliente.getId());
        rejeitar(NAO_ENCONTRADO, () -> clientes.excluir(cliente.getId()));
    }

    @Test
    void impedeSaltosEDuplicidadesEPermiteCancelamentoSemApagarOrdem() {
        rejeitar(NAO_ENCONTRADO, () -> ordens.abrir(UUID.randomUUID(), "Problema"));
        UUID id = abrirOrdem();
        rejeitar(NAO_ENCONTRADO, () -> ordens.atribuirTecnico(id, UUID.randomUUID()));
        rejeitar(REGRA_NEGOCIO, () -> ordens.consultarOrcamento(id));
        rejeitar(REGRA_NEGOCIO, () -> ordens.concluirManutencao(id));
        rejeitar(REGRA_NEGOCIO, () -> ordens.registrarDiagnostico(id, "Fora do diagnóstico"));
        ordens.iniciarDiagnostico(id);
        ordens.registrarDiagnostico(id, "Diagnóstico inicial");
        rejeitar(DUPLICADO, () -> ordens.registrarDiagnostico(id, "Duplicado"));
        ordens.atualizarDiagnostico(id, "Diagnóstico ajustado");
        assertEquals("Diagnóstico ajustado", ordens.buscarCompleta(id).orElseThrow().getDiagnostico().getDescricao());
        assertEquals(StatusOrdemServico.CANCELADA, ordens.cancelarOrdem(id).getStatus());
        rejeitar(REGRA_NEGOCIO, () -> ordens.iniciarDiagnostico(id));
        rejeitar(REGRA_NEGOCIO, () -> ordens.atualizarDiagnostico(id, "Alteração indevida"));
        assertTrue(ordens.buscarCompleta(id).isPresent());
    }

    @Test
    void alteraQuantidadeComPrecoHistoricoERecusaAlteracoesAposAprovacao() {
        UUID ordem = abrirOrdem();
        var servico = catalogo.cadastrar("Limpeza", "Descrição", new BigDecimal("10.50"));
        rejeitar(VALIDACAO, () -> ordens.adicionarServico(ordem, servico.getId(), 0));
        var item = ordens.adicionarServico(ordem, servico.getId(), 1).getItens().getFirst();
        catalogo.atualizar(servico.getId(), "Descrição nova", new BigDecimal("20.00"));
        var atualizada = ordens.atualizarQuantidadeItem(ordem, item.getId(), 3);
        assertEquals(new BigDecimal("31.50"), atualizada.getValorTotal());
        assertEquals(new BigDecimal("10.50"), atualizada.getItens().getFirst().getValorUnitario());
        assertEquals(1, ordens.consultarItens(ordem).size());
        ordens.removerItem(ordem, item.getId());
        assertEquals(new BigDecimal("0.00"), ordens.consultarValorTotal(ordem));
        ordens.iniciarDiagnostico(ordem);
        ordens.apresentarOrcamento(ordem);
        rejeitar(REGRA_NEGOCIO, () -> ordens.concluirManutencao(ordem));
        ordens.aprovarOrcamento(ordens.consultarOrcamento(ordem));
        rejeitar(REGRA_NEGOCIO, () -> ordens.cancelarOrdem(ordem));
        rejeitar(REGRA_NEGOCIO, () -> ordens.adicionarServico(ordem, servico.getId(), 1));
        assertEquals(StatusOrdemServico.EM_MANUTENCAO, ordens.buscarCompleta(ordem).orElseThrow().getStatus());
    }

    @Test
    void falhaDeTotalReverteTodasAsGravacoesDoCasoComposto() {
        UUID id = abrirOrdem();
        var primeiro = catalogo.cadastrar("Serviço", "Descrição", BigDecimal.ONE);
        var caro = catalogo.cadastrar("Serviço caro", "Descrição", BigDecimal.valueOf(Long.MAX_VALUE, 2));
        assertThrows(SQLException.class, () -> banco.emTransacao(() -> {
            ordens.iniciarDiagnostico(id);
            ordens.registrarDiagnostico(id, "Diagnóstico a reverter");
            ordens.adicionarServico(id, primeiro.getId(), 1);
            rejeitar(VALIDACAO, () -> ordens.adicionarServico(id, caro.getId(), 2));
            // Uma falha que escapa do bloco externo desfaz o caso de uso inteiro.
            ordens.adicionarServico(id, caro.getId(), 2);
            return null;
        }));
        var completa = ordens.buscarCompleta(id).orElseThrow();
        assertEquals(StatusOrdemServico.ABERTA, completa.getStatus());
        assertNull(completa.getDiagnostico());
        assertTrue(completa.getItens().isEmpty());
        assertEquals(new BigDecimal("0.00"), completa.getValorTotal());
    }

    @Test
    void conclusaoAnteriorAAberturaNaoAlteraOAtendimento() throws SQLException {
        UUID id = abrirOrdem();
        ordens.iniciarDiagnostico(id);
        ordens.apresentarOrcamento(id);
        ordens.aprovarOrcamento(ordens.consultarOrcamento(id));

        Clock anterior = Clock.fixed(INSTANTE.minusMillis(1), ZoneOffset.UTC);
        var servicoComRelogioAnterior = new OrdemServicoService(banco.connectionSource(), anterior);
        rejeitar(VALIDACAO, () -> servicoComRelogioAnterior.concluirManutencao(id));
        var recuperada = ordens.buscarCompleta(id).orElseThrow();
        assertEquals(StatusOrdemServico.EM_MANUTENCAO, recuperada.getStatus());
        assertNull(recuperada.getDataConclusao());
    }

    @Test
    void exigeNovaApresentacaoQuandoComposicaoMudaMesmoComTotalIgual() throws SQLException {
        UUID id = abrirOrdem();
        var servico = catalogo.cadastrar("Avaliação", "Sem cobrança", BigDecimal.ZERO);
        ordens.iniciarDiagnostico(id);
        ordens.registrarDiagnostico(id, "Descrição original");
        var item = ordens.adicionarServico(id, servico.getId(), 1).getItens().getFirst();
        var anterior = ordens.apresentarOrcamento(id);

        ordens.atualizarQuantidadeItem(id, item.getId(), 2);
        var revisado = ordens.consultarOrcamento(id);
        assertEquals(anterior.valorTotal(), revisado.valorTotal());
        rejeitar(REGRA_NEGOCIO, () -> ordens.aprovarOrcamento(anterior));
        ordens.atualizarDiagnostico(id, "Descrição revisada");
        rejeitar(REGRA_NEGOCIO, () -> ordens.aprovarOrcamento(revisado));
        assertEquals(StatusOrdemServico.AGUARDANDO_APROVACAO, ordens.buscarPorId(id).orElseThrow().getStatus());

        var autorizado = ordens.consultarOrcamento(id);
        assertEquals(StatusOrdemServico.EM_MANUTENCAO, ordens.aprovarOrcamento(autorizado).getStatus());
        rejeitar(REGRA_NEGOCIO, () -> ordens.aprovarOrcamento(autorizado));

        var aprovada = ordens.buscarCompleta(id).orElseThrow();
        var itemNovo = new ItemOrdemServico(aprovada, servico, 1);
        assertThrows(IllegalStateException.class, () -> aprovada.adicionarItem(itemNovo));
        var fonte = banco.connectionSource();
        assertThrows(SQLException.class, () -> new ItemOrdemServicoDao(fonte).inserir(itemNovo));
        var diagnostico = aprovada.getDiagnostico();
        assertThrows(SQLException.class, () -> new DiagnosticoDao(fonte).atualizar(
                new Diagnostico(diagnostico.getId(), aprovada, "Alteração indevida", INSTANTE)));
    }

    private UUID abrirOrdem() {
        var cliente = clientes.cadastrar("Cliente", "00123456789", "01", "c@example.test");
        var equipamento = equipamentos.cadastrar(cliente.getId(), "Notebook", "Exemplo", "A", "001");
        return ordens.abrir(equipamento.getId(), "Problema").getId();
    }

    private static void rejeitar(ServicoException.Categoria categoria, Runnable operacao) {
        assertEquals(categoria, assertThrows(ServicoException.class, operacao::run).getCategoria());
    }
}
