package com.example.studyhub.dto;

/** "respostas" tem uma letra para cada uma das 90 questões do dia, na ordem da cor, com "-" nas que ficaram em branco. */
public record CalcularTriDTO(int ano, int dia, String cor, String idioma, String respostas) {}
