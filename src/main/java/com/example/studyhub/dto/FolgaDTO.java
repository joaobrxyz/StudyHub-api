package com.example.studyhub.dto;

import java.time.LocalDate;

/** Marca ou desmarca como folga todos os dias do período, com as duas pontas. */
public record FolgaDTO(LocalDate de, LocalDate ate, boolean folga) {}
