package br.ufg.sate.api.dto;

import java.time.Instant;

public record DiagnosticoDto(String id, String descricao, Instant dataDiagnostico) {}
