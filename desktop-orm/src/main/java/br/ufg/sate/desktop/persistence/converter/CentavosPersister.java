package br.ufg.sate.desktop.persistence.converter;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.LongObjectType;
import java.math.BigDecimal;

/** Mapeia dinheiro para centavos inteiros de 64 bits. */
public final class CentavosPersister extends LongObjectType {
    private static final CentavosPersister INSTANCE = new CentavosPersister();

    private CentavosPersister() {
        super(SqlType.LONG, new Class<?>[]{BigDecimal.class});
    }

    /** Retorna a instância usada pelo ORMLite. */
    public static CentavosPersister getSingleton() {
        return INSTANCE;
    }

    /** Retorna um valor na escala de dois decimais, dentro do limite de armazenamento. */
    public static BigDecimal normalizar(BigDecimal valor) {
        return BigDecimal.valueOf(emCentavos(valor), 2);
    }

    private static long emCentavos(BigDecimal valor) {
        if (valor == null || valor.signum() < 0) {
            throw new IllegalArgumentException("O valor monetário é obrigatório e não pode ser negativo.");
        }
        try {
            return valor.movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Valor monetário fora da precisão ou do intervalo de centavos.", e);
        }
    }

    @Override
    public Object javaToSqlArg(FieldType campo, Object valor) {
        return emCentavos((BigDecimal) valor);
    }

    @Override
    public Object sqlArgToJava(FieldType campo, Object valor, int coluna) {
        return BigDecimal.valueOf((Long) valor, 2);
    }
}
