package br.ufg.sate.desktop.persistence.converter;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.SqlType;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConversoresTest {
    @Test void uuidNativoUsaStringCanonicaEReversivel() throws SQLException {
        var id = UUID.randomUUID();
        var tipo = DataType.UUID.getDataPersister();
        assertEquals(SqlType.STRING, tipo.getSqlType());
        assertEquals(id.toString(), tipo.javaToSqlArg(null, id));
        assertEquals(id, tipo.sqlArgToJava(null, id.toString(), 0));
        assertThrows(SQLException.class, () -> tipo.sqlArgToJava(null, "uuid-invalido", 0));
    }

    @Test void converteCentavosSemPerdaNosLimites() throws SQLException {
        var tipo = CentavosPersister.getSingleton();
        assertEquals(SqlType.LONG, tipo.getSqlType());
        for (long centavos : new long[]{0, 1, 12345, Long.MAX_VALUE}) {
            var valor = BigDecimal.valueOf(centavos, 2);
            assertEquals(centavos, tipo.javaToSqlArg(null, valor));
            assertEquals(valor, tipo.sqlArgToJava(null, centavos, 0));
        }
        assertThrows(IllegalArgumentException.class, () -> tipo.javaToSqlArg(null, new BigDecimal("0.001")));
        assertThrows(IllegalArgumentException.class, () -> tipo.javaToSqlArg(null, BigDecimal.valueOf(Long.MAX_VALUE, 2).add(new BigDecimal("0.01"))));
        assertThrows(IllegalArgumentException.class, () -> tipo.javaToSqlArg(null, new BigDecimal("-0.01")));
    }

    @Test void converteInstantUtcTruncadoEMantemNulos() throws SQLException {
        var tipo = InstantMillisPersister.getSingleton();
        assertEquals(SqlType.LONG, tipo.getSqlType());
        var instante = Instant.parse("1969-12-31T23:59:59.999999999Z");
        assertEquals(-1L, tipo.javaToSqlArg(null, instante));
        assertEquals(Instant.parse("1969-12-31T23:59:59.999Z"), tipo.sqlArgToJava(null, -1L, 0));
        assertNull(tipo.javaToSqlArg(null, null));
        assertNull(tipo.sqlArgToJava(null, null, 0));
        assertThrows(IllegalArgumentException.class, () -> tipo.javaToSqlArg(null, Instant.MAX));
    }
}
