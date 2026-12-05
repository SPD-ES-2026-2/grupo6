package br.ufg.sate.desktop.model;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClienteTest {
    @Test void geraUuidENormalizaCpfSemPerderZeros() {
        var cliente = new Cliente("Cliente", " 001.234.567-89 ", "00123", "c@example.test");
        assertNotNull(cliente.getId());
        assertEquals("00123456789", cliente.getCpf());
        assertEquals("00123", cliente.getTelefone());
        assertNotEquals(cliente, new Cliente("Cliente", "00123456789", "00123", "c@example.test"));
        assertEquals("Cliente[id=" + cliente.getId() + "]", cliente.toString());
    }

    @Test void preservaUuidEComparaPelaIdentidade() {
        var id = UUID.randomUUID();
        var primeiro = new Cliente(id, "A", "00123456789", "01", "a@example.test");
        var segundo = new Cliente(id, "B", "00223456789", "02", "b@example.test");
        assertEquals(id, segundo.getId());
        assertEquals(primeiro, segundo);
        assertEquals(primeiro.hashCode(), segundo.hashCode());
        assertNotEquals(primeiro, new Tecnico(id, "A", "Eletrônica", "01", "t@example.test"));
    }

    @Test void rejeitaCpfInvalidoOuCamposObrigatoriosVazios() {
        assertThrows(IllegalArgumentException.class, () -> new Cliente(" ", "00123456789", "01", "a@example.test"));
        assertThrows(IllegalArgumentException.class, () -> new Cliente("A", "0012345678X", "01", "a@example.test"));
        assertThrows(IllegalArgumentException.class, () -> new Cliente("A", "00123456789", "", "a@example.test"));
        assertThrows(IllegalArgumentException.class, () -> new Cliente("A", "00123456789", "01", null));
    }

    @Test void construtorDeHidratacaoNaoGeraUuid() {
        var cliente = new Cliente();
        assertNull(cliente.getId());
        assertNotEquals(cliente, new Cliente());
        assertEquals(cliente, cliente);
    }
}
