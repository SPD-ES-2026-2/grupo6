package br.ufg.sate.desktop.persistence;

import br.ufg.sate.desktop.dao.*;
import br.ufg.sate.desktop.model.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteErrorCode;
import org.sqlite.SQLiteException;

import static org.junit.jupiter.api.Assertions.*;

class DaoSqliteTest {
    @TempDir Path temporario;
    private DatabaseManager banco;
    private ClienteDao clientes;
    private EquipamentoDao equipamentos;
    private TecnicoDao tecnicos;
    private ServicoDao servicos;
    private OrdemServicoDao ordens;
    private DiagnosticoDao diagnosticos;
    private ItemOrdemServicoDao itens;

    @BeforeEach
    void abrirBanco() throws Exception {
        banco = new DatabaseManager(temporario.resolve("dao.db"));
        var fonte = banco.connectionSource();
        clientes = new ClienteDao(fonte);
        equipamentos = new EquipamentoDao(fonte);
        tecnicos = new TecnicoDao(fonte);
        servicos = new ServicoDao(fonte);
        ordens = new OrdemServicoDao(fonte);
        diagnosticos = new DiagnosticoDao(fonte);
        itens = new ItemOrdemServicoDao(fonte);
    }

    @AfterEach
    void fecharBanco() throws SQLException {
        if (banco != null) {
            banco.close();
        }
    }

    @Test
    void consultaClientePorCpfENomeEValidaUnicidade() throws SQLException {
        var cliente = cliente();
        assertEquals(cliente, clientes.buscarPorCpf("001.234.567-89").orElseThrow());
        assertEquals(List.of(cliente), clientes.buscarPorNome("Cliente 'A'"));
        assertTrue(clientes.buscarPorNome("' OR 1=1 --").isEmpty());
        assertTrue(clientes.buscarPorCpf("00223456789").isEmpty());
        assertTrue(clientes.listar().contains(cliente));
        assertThrows(IllegalArgumentException.class, () -> clientes.buscarPorId(null));
        assertErroSqlite(SQLiteErrorCode.SQLITE_CONSTRAINT_PRIMARYKEY, () -> clientes.inserir(
                new Cliente(cliente.getId(), "Outro", "00323456789", "02", "outro@example.test")));
        assertErroSqlite(SQLiteErrorCode.SQLITE_CONSTRAINT_UNIQUE, () -> clientes.inserir(
                new Cliente("Outro", cliente.getCpf(), "02", "outro@example.test")));
        assertTrue(clientes.atualizar(new Cliente(cliente.getId(), "Novo", cliente.getCpf(), "002", cliente.getEmail())));
        assertEquals("002", clientes.buscarPorId(cliente.getId()).orElseThrow().getTelefone());
        assertTrue(clientes.excluir(cliente.getId()));
        assertFalse(clientes.excluir(cliente.getId()));
        assertTrue(clientes.buscarPorId(cliente.getId()).isEmpty());
    }

    @Test
    void persisteEquipamentosDoMesmoClienteEProtegeVinculos() throws SQLException {
        var cliente = cliente();
        var primeiro = equipamento(cliente, "001");
        var segundo = equipamento(cliente, "001");
        assertEquals(2, equipamentos.listarPorCliente(cliente.getId()).size());
        assertEquals(2, equipamentos.buscarPorNumeroSerie("001").size());
        assertTrue(equipamentos.buscarPorNumeroSerie("não cadastrado").isEmpty());
        assertTrue(equipamentos.listarPorCliente(UUID.randomUUID()).isEmpty());
        assertEquals(cliente.getId(), equipamentos.buscarPorId(primeiro.getId()).orElseThrow().getCliente().getId());
        assertTrue(equipamentos.atualizar(new Equipamento(primeiro.getId(), "Notebook", "Marca", "B", "001", cliente)));
        assertEquals("B", equipamentos.buscarPorId(primeiro.getId()).orElseThrow().getModelo());
        assertErroDeReferencia(() -> clientes.excluir(cliente.getId()));
        var ausente = new Cliente("Ausente", "00223456789", "02", "outro@example.test");
        assertErroDeReferencia(() -> equipamento(ausente, "002"));
        assertTrue(equipamentos.excluir(segundo.getId()));
        assertEquals(List.of(primeiro), equipamentos.listarPorCliente(cliente.getId()));
    }

    @Test
    void cadastraAtualizaConsultaEExcluiTecnicosEServicos() throws SQLException {
        var tecnico = new Tecnico("Tecnico", "Eletrônica", "01", "tecnico@example.test");
        var servico = servico("Limpeza", "80.00");
        tecnicos.inserir(tecnico);
        assertEquals(List.of(tecnico), tecnicos.buscarPorNome("Tecnico"));
        assertEquals(List.of(tecnico), tecnicos.buscarPorEspecialidade("Eletrônica"));
        assertTrue(tecnicos.buscarPorEspecialidade("Suporte").isEmpty());
        assertTrue(tecnicos.atualizar(new Tecnico(tecnico.getId(), "Tecnico", "Suporte", "01", tecnico.getEmail())));
        assertEquals("Suporte", tecnicos.buscarPorId(tecnico.getId()).orElseThrow().getEspecialidade());
        servico.atualizarValorBase(new BigDecimal("120.15"));
        assertTrue(servicos.atualizar(servico));
        assertEquals(new BigDecimal("120.15"), servicos.buscarPorId(servico.getId()).orElseThrow().getValorBase());
        assertEquals(List.of(servico), servicos.buscarPorNome("Limpeza"));
        assertTrue(servicos.buscarPorNome("Instalação").isEmpty());
        assertTrue(tecnicos.excluir(tecnico.getId()));
        assertTrue(servicos.excluir(servico.getId()));
        assertTrue(tecnicos.listar().isEmpty());
        assertTrue(servicos.listar().isEmpty());
    }

    @Test
    void consultaOrdensOrdenadasECarregaReferenciasExplicitamente() throws SQLException {
        var cliente = cliente();
        var equip = equipamento(cliente, "001");
        var outra = equipamento(cliente, "002");
        var antiga = ordem(equip, Instant.EPOCH);
        var recente = ordem(equip, Instant.EPOCH.plusMillis(4));
        var intermediaria = ordem(outra, Instant.EPOCH.plusMillis(2));
        var tecnico = new Tecnico("Técnico", "Placas", "01", "t@example.test");
        tecnicos.inserir(tecnico);
        recente.atribuirTecnico(tecnico);
        recente.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        assertTrue(ordens.atualizar(recente));
        assertEquals(List.of(recente, antiga), ordens.listarPorEquipamento(equip.getId()));
        assertEquals(List.of(recente, antiga), ordens.historicoPorEquipamento(equip.getId()));
        assertEquals(List.of(recente, intermediaria, antiga), ordens.listarPorCliente(cliente.getId()));
        assertEquals(List.of(recente), ordens.listarPorTecnico(tecnico.getId()));
        assertEquals(List.of(recente), ordens.listarPorStatus(StatusOrdemServico.EM_DIAGNOSTICO));
        assertTrue(ordens.listarPorCliente(UUID.randomUUID()).isEmpty());
        assertTrue(ordens.listarPorTecnico(UUID.randomUUID()).isEmpty());
        var basica = ordens.buscarPorId(recente.getId()).orElseThrow();
        assertThrows(IllegalStateException.class, basica::getItens);
        var completa = ordens.buscarCompleta(recente.getId()).orElseThrow();
        assertEquals(equip.getModelo(), completa.getEquipamento().getModelo());
        assertEquals(cliente.getNome(), completa.getEquipamento().getCliente().getNome());
        assertEquals("Técnico", completa.getTecnico().getNome());
        assertTrue(completa.getItens().isEmpty());
        assertTrue(ordens.buscarCompleta(UUID.randomUUID()).isEmpty());
        assertErroDeReferencia(() -> equipamentos.excluir(equip.getId()));
        assertErroDeReferencia(() -> tecnicos.excluir(tecnico.getId()));
        assertTrue(ordens.excluir(antiga.getId()));
    }

    @Test
    void garanteDiagnosticoUnicoECarregaComposicaoUmParaUm() throws SQLException {
        var ordem = ordem(equipamento(cliente(), "001"), Instant.EPOCH);
        assertTrue(diagnosticos.buscarPorOrdem(ordem.getId()).isEmpty());
        var diagnostico = new Diagnostico(ordem, "Aquecimento", Instant.EPOCH.plusMillis(1));
        diagnosticos.inserir(diagnostico);
        assertErroSqlite(SQLiteErrorCode.SQLITE_CONSTRAINT_UNIQUE,
                () -> diagnosticos.inserir(new Diagnostico(ordem, "Outro", Instant.EPOCH)));
        var atualizado = new Diagnostico(diagnostico.getId(), ordem, "Aquecimento confirmado", Instant.EPOCH);
        assertTrue(diagnosticos.atualizar(atualizado));
        assertEquals(atualizado, diagnosticos.buscarPorOrdem(ordem.getId()).orElseThrow());
        var completa = ordens.buscarCompleta(ordem.getId()).orElseThrow();
        assertEquals("Aquecimento confirmado", completa.getDiagnostico().getDescricao());
        assertSame(completa, completa.getDiagnostico().getOrdemServico());
        assertErroDeReferencia(() -> ordens.excluir(ordem.getId()));
        assertTrue(diagnosticos.excluir(diagnostico.getId()));
        assertNull(ordens.buscarCompleta(ordem.getId()).orElseThrow().getDiagnostico());
    }

    @Test
    void preservaHistoricoEmVinculosMuitosParaMuitosERecalculaTotal() throws SQLException {
        var equip = equipamento(cliente(), "001");
        var primeira = ordem(equip, Instant.EPOCH);
        var segunda = ordem(equip, Instant.EPOCH);
        var limpeza = servico("Limpeza", "10.25");
        var reparo = servico("Reparo", "12.30");
        var primeiro = new ItemOrdemServico(primeira, limpeza, 2);
        itens.inserir(primeiro);
        itens.inserir(new ItemOrdemServico(primeira, reparo, 1));
        itens.inserir(new ItemOrdemServico(segunda, limpeza, 1));
        limpeza.atualizarValorBase(new BigDecimal("100.00"));
        servicos.atualizar(limpeza);
        assertEquals(2, itens.listarPorServico(limpeza.getId()).size());
        assertEquals(2, itens.listarPorOrdem(primeira.getId()).size());
        assertEquals(new BigDecimal("10.25"), itens.buscarPorId(primeiro.getId()).orElseThrow().getValorUnitario());
        assertEquals(new BigDecimal("32.80"), ordens.buscarCompleta(primeira.getId()).orElseThrow().getValorTotal());
        assertThrows(SQLException.class, () -> itens.atualizar(
                new ItemOrdemServico(primeiro.getId(), primeira, limpeza, 3, limpeza.getValorBase())));
        assertTrue(itens.atualizar(new ItemOrdemServico(primeiro.getId(), primeira, limpeza, 3, primeiro.getValorUnitario())));
        var completa = ordens.buscarCompleta(primeira.getId()).orElseThrow();
        assertEquals(new BigDecimal("43.05"), completa.calcularValorTotal());
        var itemCarregado = completa.getItens().stream().filter(primeiro::equals).findFirst().orElseThrow();
        assertSame(completa, itemCarregado.getOrdemServico());
        assertEquals("Limpeza", itemCarregado.getServico().getNome());
        assertErroDeReferencia(() -> servicos.excluir(limpeza.getId()));
        assertTrue(itens.excluir(primeiro.getId()));
        assertEquals(new BigDecimal("12.30"), ordens.buscarCompleta(primeira.getId()).orElseThrow().getValorTotal());
        assertTrue(itens.listarPorOrdem(UUID.randomUUID()).isEmpty());
        assertTrue(itens.listarPorServico(UUID.randomUUID()).isEmpty());
    }

    @Test
    void confirmaERetraiTransacoesCompartilhadasEntreDaos() throws SQLException {
        banco.emTransacao(() -> {
            equipamento(cliente(), "001");
            return null;
        });
        assertEquals(1, clientes.listar().size());
        assertEquals(1, equipamentos.listar().size());
        var falha = assertThrows(SQLException.class, () -> banco.emTransacao(() -> {
            var outroCliente = new Cliente("Outro", "00223456789", "02", "outro@example.test");
            clientes.inserir(outroCliente);
            var equip = equipamento(outroCliente, "002");
            var ordem = ordem(equip, Instant.EPOCH);
            var servico = servico("Reparo", "12.30");
            itens.inserir(new ItemOrdemServico(ordem, servico, 2));
            equipamento(new Cliente("Ausente", "00323456789", "03", "x@example.test"), "003");
            return null;
        }));
        assertEquals(SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY, erroSqlite(falha).getResultCode());
        assertEquals(1, clientes.listar().size());
        assertEquals(1, equipamentos.listar().size());
        assertTrue(ordens.listar().isEmpty());
        assertTrue(itens.listar().isEmpty());
        assertTrue(servicos.listar().isEmpty());
    }

    @Test
    void rejeitaMutacoesEmOrdensEntreguesMesmoComInstanciaAntiga() throws SQLException {
        var ordem = ordem(equipamento(cliente(), "001"), Instant.EPOCH);
        var catalogo = servico("Limpeza", "5.00");
        var item = new ItemOrdemServico(ordem, catalogo, 1);
        itens.inserir(item);
        var completa = ordens.buscarCompleta(ordem.getId()).orElseThrow();
        completa.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        ordens.atualizar(completa);
        completa.alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        ordens.atualizar(completa);
        completa.aprovarOrcamentoEIniciarManutencao();
        ordens.atualizar(completa);
        completa.concluir(Instant.EPOCH);
        ordens.atualizar(completa);
        completa.alterarStatus(StatusOrdemServico.ENTREGUE);
        ordens.atualizar(completa);
        assertThrows(SQLException.class, () -> itens.inserir(new ItemOrdemServico(ordem, catalogo, 1)));
        assertThrows(SQLException.class, () -> itens.excluir(item.getId()));
        assertThrows(SQLException.class, () -> ordens.atualizar(ordem));
        assertEquals(StatusOrdemServico.ENTREGUE, ordens.buscarPorId(ordem.getId()).orElseThrow().getStatus());
    }

    @Test
    void protegeDiagnosticoDeOrdensEncerradas() throws SQLException {
        var equip = equipamento(cliente(), "001");
        var ordem = ordem(equip, Instant.EPOCH);
        var diagnostico = new Diagnostico(ordem, "Original", Instant.EPOCH);
        diagnosticos.inserir(diagnostico);
        ordem.alterarStatus(StatusOrdemServico.CANCELADA);
        ordens.atualizar(ordem);
        assertThrows(SQLException.class, () -> diagnosticos.atualizar(
                new Diagnostico(diagnostico.getId(), ordem, "Alterado", Instant.EPOCH)));
        assertThrows(SQLException.class, () -> diagnosticos.excluir(diagnostico.getId()));
        assertEquals("Original", diagnosticos.buscarPorOrdem(ordem.getId()).orElseThrow().getDescricao());
        var semDiagnostico = ordem(equip, Instant.EPOCH);
        semDiagnostico.alterarStatus(StatusOrdemServico.CANCELADA);
        ordens.atualizar(semDiagnostico);
        assertThrows(SQLException.class, () -> diagnosticos.inserir(
                new Diagnostico(semDiagnostico, "Inadequado", Instant.EPOCH)));
        assertTrue(diagnosticos.buscarPorOrdem(semDiagnostico.getId()).isEmpty());
    }

    @Test
    void erroInesperadoTambemDesfazGravacaoERelancaInstanciaOriginal() throws SQLException {
        var inesperado = new AssertionError("Falha deliberada no teste");
        assertSame(inesperado, assertThrows(AssertionError.class, () -> banco.emTransacao(() -> {
            cliente();
            throw inesperado;
        })));
        assertTrue(clientes.listar().isEmpty());
    }

    private Cliente cliente() throws SQLException {
        var cliente = new Cliente("Cliente 'A'", "00123456789", "001", "cliente@example.test");
        clientes.inserir(cliente);
        return cliente;
    }

    private Equipamento equipamento(Cliente cliente, String serie) throws SQLException {
        var equip = new Equipamento("Notebook", "Marca", "Modelo", serie, cliente);
        equipamentos.inserir(equip);
        return equip;
    }

    private OrdemServico ordem(Equipamento equip, Instant instante) throws SQLException {
        var ordem = new OrdemServico(equip, instante, "Aquecimento");
        ordens.inserir(ordem);
        return ordem;
    }

    private Servico servico(String nome, String valor) throws SQLException {
        var servico = new Servico(nome, "Descrição", new BigDecimal(valor));
        servicos.inserir(servico);
        return servico;
    }

    private static void assertErroDeReferencia(SqlOperacao operacao) {
        // ON DELETE RESTRICT pode ser reportado como CONSTRAINT_TRIGGER pelo SQLite.
        var codigo = erroSqlite(assertThrows(SQLException.class, operacao::executar)).getResultCode();
        assertTrue(codigo == SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY
                || codigo == SQLiteErrorCode.SQLITE_CONSTRAINT_TRIGGER);
    }

    private static void assertErroSqlite(SQLiteErrorCode esperado, SqlOperacao operacao) {
        assertEquals(esperado, erroSqlite(assertThrows(SQLException.class, operacao::executar)).getResultCode());
    }

    private static SQLiteException erroSqlite(SQLException falha) {
        for (Throwable causa = falha; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLiteException erro) {
                return erro;
            }
        }
        throw new AssertionError("O SQLite deveria ter rejeitado a operação", falha);
    }

    @FunctionalInterface
    interface SqlOperacao {
        void executar() throws SQLException;
    }
}
