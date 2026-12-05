package br.ufg.sate.desktop.persistence;

import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.Callable;

/** Coordena transações ORMLite com exclusão mútua por fonte de conexão. */
public final class Transacoes {
    private Transacoes() {
    }

    /** Confirma a operação ou desfaz suas gravações preservando a origem da falha. */
    public static <T> T executar(ConnectionSource fonte, Callable<T> operacao) throws SQLException {
        Objects.requireNonNull(operacao, "operacao");
        synchronized (fonte) {
            try {
                return TransactionManager.callInTransaction(fonte, () -> {
                    try {
                        return operacao.call();
                    } catch (Error erro) {
                        // O ORMLite 6.1 só aciona o rollback para Exception.
                        throw new ErroTransacional(erro);
                    }
                });
            } catch (ErroTransacional falha) {
                Error original = (Error) falha.getCause();
                for (Throwable detalhe : falha.getSuppressed()) {
                    original.addSuppressed(detalhe);
                }
                throw original;
            }
        }
    }

    private static final class ErroTransacional extends SQLException {
        private static final long serialVersionUID = 1L;

        private ErroTransacional(Error causa) {
            super("Interrupção inesperada da operação transacional.", causa);
        }
    }
}
