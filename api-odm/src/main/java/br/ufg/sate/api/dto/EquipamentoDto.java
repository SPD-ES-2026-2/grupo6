package br.ufg.sate.api.dto;

public record EquipamentoDto(String id, String tipo, String marca, String modelo,
                             String numeroSerie, String clienteId) {}
