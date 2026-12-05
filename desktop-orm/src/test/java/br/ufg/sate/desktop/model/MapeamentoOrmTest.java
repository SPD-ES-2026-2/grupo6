package br.ufg.sate.desktop.model;

import br.ufg.sate.desktop.persistence.converter.CentavosPersister;
import br.ufg.sate.desktop.persistence.converter.InstantMillisPersister;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.jdbc.db.SqliteDatabaseType;
import com.j256.ormlite.table.DatabaseTableConfig;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MapeamentoOrmTest {
    private static final SqliteDatabaseType SQLITE = new SqliteDatabaseType();

    @Test
    void reconheceSeteTabelasComUuidAtribuidoPelaAplicacao() throws Exception {
        Map<Class<?>, String> tabelas = Map.of(
                Cliente.class, "cliente",
                Equipamento.class, "equipamento",
                Tecnico.class, "tecnico",
                OrdemServico.class, "ordem_servico",
                Diagnostico.class, "diagnostico",
                Servico.class, "servico",
                ItemOrdemServico.class, "item_ordem_servico");
        for (var tabela : tabelas.entrySet()) {
            Class<?> classe = tabela.getKey();
            var config = DatabaseTableConfig.fromClass(SQLITE, classe);
            assertEquals(tabela.getValue(), config.getTableName());
            assertNotNull(classe.getDeclaredConstructor());
            FieldType id = campo(classe, "id");
            assertTrue(id.isId());
            assertFalse(id.isGeneratedId());
            assertFalse(id.isCanBeNull());
            assertSame(DataType.UUID.getDataPersister(), id.getDataPersister());
        }
    }

    @Test
    void reconheceReferenciasObrigatoriasEOpcionalSemColunasCirculares() throws SQLException {
        assertVinculo(Equipamento.class, "cliente_id", false);
        assertVinculo(OrdemServico.class, "equipamento_id", false);
        assertVinculo(OrdemServico.class, "tecnico_id", true);
        assertVinculo(Diagnostico.class, "ordem_servico_id", false);
        assertVinculo(ItemOrdemServico.class, "ordem_servico_id", false);
        assertVinculo(ItemOrdemServico.class, "servico_id", false);
        assertTrue(campo(Cliente.class, "cpf").isUnique());
        assertTrue(campo(Diagnostico.class, "ordem_servico_id").isUnique());
        assertEquals(8, DatabaseTableConfig.fromClass(SQLITE, OrdemServico.class).getFieldTypes(SQLITE).length);
    }

    @Test
    void resolveOsPersistersDaVersaoConfigurada() throws SQLException {
        assertSame(DataType.ENUM_STRING.getDataPersister(), campo(OrdemServico.class, "status").getDataPersister());
        assertSame(CentavosPersister.getSingleton(), campo(Servico.class, "valor_base").getDataPersister());
        assertSame(CentavosPersister.getSingleton(), campo(ItemOrdemServico.class, "valor_unitario").getDataPersister());
        assertSame(CentavosPersister.getSingleton(), campo(OrdemServico.class, "valor_total").getDataPersister());
        assertSame(InstantMillisPersister.getSingleton(), campo(Diagnostico.class, "data_diagnostico").getDataPersister());
        assertSame(InstantMillisPersister.getSingleton(), campo(OrdemServico.class, "data_abertura").getDataPersister());
        FieldType conclusao = campo(OrdemServico.class, "data_conclusao");
        assertSame(InstantMillisPersister.getSingleton(), conclusao.getDataPersister());
        assertTrue(conclusao.isCanBeNull());
    }

    private static void assertVinculo(Class<?> tipo, String nome, boolean opcional) throws SQLException {
        FieldType vinculo = campo(tipo, nome);
        assertTrue(vinculo.isForeign());
        assertEquals(opcional, vinculo.isCanBeNull());
        assertFalse(vinculo.getField().getAnnotation(DatabaseField.class).foreignAutoRefresh());
    }

    private static FieldType campo(Class<?> tipo, String nome) throws SQLException {
        var config = DatabaseTableConfig.fromClass(SQLITE, tipo);
        return Arrays.stream(config.getFieldTypes(SQLITE))
                .filter(campo -> nome.equals(campo.getColumnName()))
                .findFirst().orElseThrow();
    }
}
