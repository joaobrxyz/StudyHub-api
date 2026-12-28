package com.example.studyhub.dto;

import com.example.studyhub.model.Reporte.Motivo;

public record NovoReporteDTO(String questaoId, Motivo motivo, String detalhe) {}
