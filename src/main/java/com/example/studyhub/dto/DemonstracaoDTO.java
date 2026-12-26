package com.example.studyhub.dto;

import com.example.studyhub.model.Questao;

import java.util.List;

/** Amostra de uma trilha para quem ainda não tem conta. */
public record DemonstracaoDTO(List<Questao> questoes, List<FlashcardDTO> cartoes) {}
