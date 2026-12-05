package br.ufg.sate.desktop.service;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.sqlite.SQLiteErrorCode;
import org.sqlite.SQLiteException;

import static br.ufg.sate.desktop.service.ServicoException.Categoria.*;
import static org.junit.jupiter.api.Assertions.*;

class OperacoesTest {
    @Test
    void traduzUnicidadePeloCodigoSemExporMensagemTecnica() {
        var falha = new SQLException("Falha no DAO",
                new SQLiteException("cpf fictício 00123456789", SQLiteErrorCode.SQLITE_CONSTRAINT_UNIQUE));
        var erro = Operacoes.traduzir(falha, "Vínculo existente.");
        assertEquals(DUPLICADO, erro.getCategoria());
        assertFalse(erro.getMessage().contains("00123456789"));
        assertSame(falha, erro.getCause());
    }

    @Test
    void traduzReferenciaComAMensagemDoCasoDeUso() {
        var falha = new SQLiteException("Texto irrelevante do driver", SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY);
        var erro = Operacoes.traduzir(falha, "Equipamento vinculado a uma ordem de serviço.");
        assertEquals(REGRA_NEGOCIO, erro.getCategoria());
        assertEquals("Equipamento vinculado a uma ordem de serviço.", erro.getMessage());
        assertSame(falha, erro.getCause());
    }

    @Test
    void recuperaErroDeNegocioEncapsuladoPeloOrmlite() {
        var original = new ServicoException(NAO_ENCONTRADO, "Cliente não encontrado.");
        assertSame(original, Operacoes.traduzir(new SQLException("Transação desfeita", original), "Vínculo."));
    }

    @Test
    void diferenciaValidacaoDeFalhaInesperadaDoBanco() {
        var campo = new IllegalArgumentException("Dado inválido: cliente@example.test");
        var validacao = Operacoes.traduzir(new SQLException("Rollback", campo), "Vínculo.");
        assertEquals(VALIDACAO, validacao.getCategoria());
        assertFalse(validacao.getMessage().contains("cliente@example.test"));
        var falha = new SQLException("Caminho local do banco é informação técnica");
        var erro = Operacoes.traduzir(falha, "Vínculo.");
        assertEquals(PERSISTENCIA, erro.getCategoria());
        assertEquals("Não foi possível concluir a operação no banco de dados.", erro.getMessage());
        assertSame(falha, erro.getCause());
    }
}
