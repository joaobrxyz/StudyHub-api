package com.example.studyhub.dto;

import java.util.Map;

/** "respostas" vai da questão para o índice da alternativa, como "2", ou vazio se ficou em branco. */
public record EstimarTriDTO(Map<String, String> respostas) {}
