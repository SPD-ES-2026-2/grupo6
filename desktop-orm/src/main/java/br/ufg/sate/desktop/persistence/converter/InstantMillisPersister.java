package br.ufg.sate.desktop.persistence.converter;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.LongObjectType;
import com.j256.ormlite.support.DatabaseResults;
import java.sql.SQLException;
import java.time.Instant;

/** Mapeia instantes UTC para milissegundos desde a época Unix. */
public final class InstantMillisPersister extends LongObjectType {
    private static final InstantMillisPersister INSTANCE = new InstantMillisPersister();

    private InstantMillisPersister() {
        super(SqlType.LONG, new Class<?>[]{Instant.class});
    }

    /** Retorna a instância usada pelo ORMLite. */
    public static InstantMillisPersister getSingleton() {
        return INSTANCE;
    }

    /** Ajusta a precisão a milissegundos preservando a época e o fuso UTC. */
    public static Instant normalizar(Instant valor) {
        return Instant.ofEpochMilli(emMilissegundos(valor));
    }

    private static long emMilissegundos(Instant valor) {
        try {
            return valor.toEpochMilli();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Instante fora do intervalo de milissegundos.", e);
        }
    }

    @Override
    public Object javaToSqlArg(FieldType campo, Object valor) {
        return valor == null ? null : emMilissegundos((Instant) valor);
    }

    @Override
    public Object resultToSqlArg(FieldType campo, DatabaseResults resultados, int coluna) throws SQLException {
        long milissegundos = resultados.getLong(coluna);
        return resultados.wasNull(coluna) ? null : milissegundos;
    }

    @Override
    public Object sqlArgToJava(FieldType campo, Object valor, int coluna) {
        return valor == null ? null : Instant.ofEpochMilli((Long) valor);
    }
}
