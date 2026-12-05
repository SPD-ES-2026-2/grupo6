package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.persistence.DatabaseManager;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AberturaDesktopTest {
    @TempDir Path pasta;

    @Test
    void abreComTecnicoOpcionalEReverteOrdemSeAtribuicaoFalhar() throws Exception {
        try (var banco = new DatabaseManager(pasta.resolve("abertura.db"))) {
            var fonte = banco.connectionSource();
            var cliente = new ClienteService(fonte).cadastrar("Cliente", "00123456789", "01", "c@example.test");
            var equipamento = new EquipamentoService(fonte).cadastrar(cliente.getId(), "Notebook", "Marca", "A", "001");
            var tecnico = new TecnicoService(fonte).cadastrar("Técnico", "Eletrônica", "02", "t@example.test");
            var relogio = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
            var ordens = new OrdemServicoService(fonte, relogio);

            var falha = assertThrows(ServicoException.class,
                    () -> ordens.abrir(equipamento.getId(), "Problema", UUID.randomUUID()));
            assertEquals(ServicoException.Categoria.NAO_ENCONTRADO, falha.getCategoria());
            assertTrue(ordens.listar().isEmpty());

            var comTecnico = ordens.abrir(equipamento.getId(), "Problema", tecnico.getId());
            assertEquals(tecnico, comTecnico.getTecnico());
            assertEquals(StatusOrdemServico.ABERTA, comTecnico.getStatus());
            assertEquals(Instant.EPOCH, comTecnico.getDataAbertura());

            var semTecnico = ordens.abrir(equipamento.getId(), "Problema", null);
            assertNull(semTecnico.getTecnico());
            assertEquals(2, ordens.listar().size());
        }
    }
}
