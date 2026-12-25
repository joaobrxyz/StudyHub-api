package com.example.studyhub.dto;

import java.time.LocalDate;

/** Cartão como o aluno vê. "proximaRevisao" é null se ele ainda não estudou o cartão. */
public record FlashcardDTO(String id, String trilha, String disciplina, String tituloDisciplina,
                           String tema, String tituloTema, String frente, String verso, String fonte,
                           boolean proprio, LocalDate proximaRevisao) {}
