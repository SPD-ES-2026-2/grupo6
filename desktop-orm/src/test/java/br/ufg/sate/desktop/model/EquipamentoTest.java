package br.ufg.sate.desktop.model;


import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EquipamentoTest {
    @Test void vinculaUmClienteComIdentidadeValida() {
        var cliente = new Cliente("A", "00123456789", "01", "a@example.test");
        var equipamento = new Equipamento("Notebook", "Marca", "Modelo", "001", cliente);
        assertSame(cliente, equipamento.getCliente());
        assertEquals("001", equipamento.getNumeroSerie());
    }

    @Test void rejeitaClienteAusenteOuNaoHidratadoETextoVazio() {
        assertThrows(IllegalArgumentException.class, () -> new Equipamento("Tipo", "Marca", "Modelo", "001", null));
        assertThrows(IllegalArgumentException.class, () -> new Equipamento("Tipo", "Marca", "Modelo", "001", new Cliente()));
        var cliente = new Cliente("A", "00123456789", "01", "a@example.test");
        assertThrows(IllegalArgumentException.class, () -> new Equipamento("Tipo", "Marca", "Modelo", " ", cliente));
    }
}
