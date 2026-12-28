package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/** "dias" vai de 1 (segunda) a 7 (domingo). Vazio ou ausente vale por todos os dias. */
public record PlanoTrilhaDTO(LocalDate dataProva, List<Integer> dias) {}
