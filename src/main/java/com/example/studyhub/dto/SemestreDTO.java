package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Matérias que o aluno cursa neste semestre. "provas" tem a data de cada uma que já foi marcada. "dias" vai de
 * 1 (segunda) a 7 (domingo).
 */
public record SemestreDTO(List<String> materias, Map<String, LocalDate> provas, List<Integer> dias) {}
