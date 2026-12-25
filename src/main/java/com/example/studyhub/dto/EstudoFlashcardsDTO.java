package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/** "restantesHoje" é null para quem não tem limite. "proximaRevisao" é a data do próximo cartão a voltar. */
public record EstudoFlashcardsDTO(List<FlashcardDTO> cartoes, Integer restantesHoje, LocalDate proximaRevisao) {}
