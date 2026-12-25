package com.example.studyhub.dto;

public record SalvarFlashcardDTO(String trilha, String disciplina, String tema,
                                 String frente, String verso, String fonte, String questaoId) {}
