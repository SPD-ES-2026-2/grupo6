package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.persistence.Transacoes;
import com.j256.ormlite.support.ConnectionSource;
import java.util.Optional;
import java.util.concurrent.Callable;
import org.sqlite.SQLiteException;

import static br.ufg.sate.desktop.service.ServicoException.Categoria.*;

final class Operacoes {
    private Operacoes() {
    }

    static <T> T executar(Callable<T> operacao) {
        return executar(operacao, "A operação é impedida por um vínculo existente ou ausente.");
    }

    static <T> T executar(Callable<T> operacao, String mensagemVinculo) {
        try {
            return operacao.call();
        } catch (Exception falha) {
            throw traduzir(falha, mensagemVinculo);
        }
    }

    static <T> T transacao(ConnectionSource fonte, Callable<T> operacao) {
        return executar(() -> Transacoes.executar(fonte, operacao));
    }

    static <T> T exigir(Optional<T> registro, String mensagem) {
        return registro.orElseThrow(() -> new ServicoException(NAO_ENCONTRADO, mensagem));
    }

    static void exigirAlteracao(boolean alterou, String mensagem) {
        if (!alterou) {
            throw new ServicoException(NAO_ENCONTRADO, mensagem);
        }
    }

    static ServicoException traduzir(Exception falha, String mensagemVinculo) {
        for (Throwable causa = falha; causa != null; causa = causa.getCause()) {
            if (causa instanceof ServicoException servico) {
                return servico;
            }
            if (causa instanceof SQLiteException sqlite) {
                return switch (sqlite.getResultCode()) {
                    case SQLITE_CONSTRAINT_UNIQUE, SQLITE_CONSTRAINT_PRIMARYKEY ->
                            new ServicoException(DUPLICADO, "Já existe um registro com a mesma identificação.", falha);
                    case SQLITE_CONSTRAINT_FOREIGNKEY, SQLITE_CONSTRAINT_TRIGGER ->
                            new ServicoException(REGRA_NEGOCIO, mensagemVinculo, falha);
                    case SQLITE_CONSTRAINT_NOTNULL, SQLITE_CONSTRAINT_CHECK, SQLITE_CONSTRAINT_DATATYPE ->
                            new ServicoException(VALIDACAO, "Os dados violam uma restrição de cadastro.", falha);
                    default -> erroDePersistencia(falha);
                };
            }
            if (causa instanceof IllegalArgumentException) {
                return new ServicoException(VALIDACAO, "Os dados informados são inválidos. Verifique os campos.", falha);
            }
            if (causa instanceof IllegalStateException) {
                return new ServicoException(REGRA_NEGOCIO, "A operação não é permitida na situação atual.", falha);
            }
        }
        return erroDePersistencia(falha);
    }

    private static ServicoException erroDePersistencia(Exception falha) {
        return new ServicoException(PERSISTENCIA, "Não foi possível concluir a operação no banco de dados.", falha);
    }
}
