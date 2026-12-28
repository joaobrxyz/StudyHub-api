package com.example.studyhub.dto;

import com.example.studyhub.model.PlanoTrilha.Nivel;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Escolhas do aluno; só a data é obrigatória. "dias" vai de 1 (segunda) a 7 (domingo). "minutos" tem o tempo de
 * segunda a domingo, com 0 nos dias livres, e vale no lugar de "dias". "niveis" usa o slug da matéria.
 */
public record PlanoTrilhaDTO(LocalDate dataProva, List<Integer> dias, List<Integer> minutos,
                             Map<String, Nivel> niveis) {}
